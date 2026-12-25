package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.finance.domain.CommissionMonthlyAccrualFact;
import com.yunshangdongshi.finance.domain.PaidOrderWithoutCommissionAccrual;
import com.yunshangdongshi.finance.persistence.CommissionMonthlyReconciliationMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class CommissionMonthlyReconciliationService {
    private static final int ISSUE_LIMIT = 200;

    private final CommissionMonthlyReconciliationMapper mapper;
    private final FinanceReportScopeResolver scopeResolver;
    private final Clock clock;

    public CommissionMonthlyReconciliationService(
            CommissionMonthlyReconciliationMapper mapper,
            FinanceReportScopeResolver scopeResolver,
            Clock clock
    ) {
        this.mapper = mapper;
        this.scopeResolver = scopeResolver;
        this.clock = clock;
    }

    public MonthlyReconciliationView check(
            long operatorUserId,
            YearMonth month,
            Long villageId
    ) {
        if (month == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "核对月份不能为空");
        }
        if (villageId != null && villageId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "村庄编号不合法");
        }
        YearMonth currentMonth = YearMonth.now(
                clock.withZone(ZoneOffset.UTC)
        );
        if (month.isAfter(currentMonth)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "不能核对未来月份"
            );
        }
        FinanceReportScope scope =
                scopeResolver.resolveCommissionRead(
                        operatorUserId, villageId
                );
        LocalDateTime from = month.atDay(1).atStartOfDay();
        LocalDateTime to = month.plusMonths(1).atDay(1).atStartOfDay();
        List<CommissionMonthlyAccrualFact> facts =
                mapper.selectAccrualFacts(
                        from,
                        to,
                        scope.requestedVillageId(),
                        scope.allVillages(),
                        scope.allowedVillageIds(),
                        scope.deniedVillageIds()
                );
        List<PaidOrderWithoutCommissionAccrual> missing =
                mapper.selectPaidOrdersWithoutAccrual(
                        from,
                        to,
                        scope.requestedVillageId(),
                        scope.allVillages(),
                        scope.allowedVillageIds(),
                        scope.deniedVillageIds()
                );

        Map<Long, MutableSummary> summaries = new TreeMap<>();
        List<Issue> issues = new ArrayList<>();
        for (PaidOrderWithoutCommissionAccrual order : missing) {
            MutableSummary summary = summaries.computeIfAbsent(
                    order.villageId(), key -> new MutableSummary()
            );
            summary.missingAccrualCount++;
            summary.issueCount++;
            issues.add(new Issue(
                    "MISSING_ACCRUAL",
                    order.orderNo(),
                    order.villageId(),
                    "已支付订单缺少佣金计提"
            ));
        }
        for (CommissionMonthlyAccrualFact fact : facts) {
            MutableSummary summary = summaries.computeIfAbsent(
                    fact.getVillageId(), key -> new MutableSummary()
            );
            summary.addFact(fact);
            for (Issue issue : factIssues(fact)) {
                summary.issueCount++;
                issues.add(issue);
            }
        }

        List<Summary> villages = summaries.entrySet().stream()
                .map(entry -> entry.getValue().view(entry.getKey()))
                .toList();
        Summary totals = totals(villages);
        boolean balanced = totals.issueCount() == 0;
        return new MonthlyReconciliationView(
                month.toString(),
                from,
                to,
                villageId,
                scope.allVillages(),
                scope.effectiveVillageIds(),
                scope.effectiveDescription(),
                balanced,
                totals,
                villages,
                issues.stream().limit(ISSUE_LIMIT).toList(),
                issues.size() > ISSUE_LIMIT,
                balanced
                        ? "核对一致；结果不代表结算或会计凭证结论"
                        : "发现 " + totals.issueCount() + " 项佣金核对问题"
        );
    }

    private List<Issue> factIssues(CommissionMonthlyAccrualFact fact) {
        List<Issue> issues = new ArrayList<>();
        BigDecimal parts = nonNull(fact.getProductWechatAmount())
                .add(nonNull(fact.getProductVirtualAmount()));
        if (fact.getCommissionBase() == null
                || fact.getCommissionBase().compareTo(parts) != 0) {
            issues.add(issue(
                    "BASE_MISMATCH",
                    fact,
                    "佣金基数与商品微信、虚拟币金额之和不一致"
            ));
        }
        if (fact.getCommissionBase() != null
                && nonNull(fact.getConfirmedBaseReduction())
                .compareTo(fact.getCommissionBase()) > 0) {
            issues.add(issue(
                    "ADJUSTMENT_EXCEEDS_BASE",
                    fact,
                    "已确认佣金基数减少额超过原成交基数"
            ));
        }
        String paymentStatus = fact.getOrderPaymentStatus();
        if (paymentStatus == null
                || !List.of("PAID", "PART_REFUNDED", "REFUNDED")
                .contains(paymentStatus)) {
            issues.add(issue(
                    "ORDER_NOT_PAID",
                    fact,
                    "佣金计提关联订单当前不是已支付状态"
            ));
        }
        boolean calculated = "CALCULATED".equals(fact.getAccrualStatus());
        boolean unconfigured = "RATE_UNCONFIGURED".equals(
                fact.getAccrualStatus()
        );
        if ((calculated && (fact.getCommissionRate() == null
                || fact.getAccruedCommissionAmount() == null))
                || (unconfigured && (fact.getCommissionRate() != null
                || fact.getAccruedCommissionAmount() != null))
                || (!calculated && !unconfigured)) {
            issues.add(issue(
                    "ACCRUAL_STATE_INCONSISTENT",
                    fact,
                    "佣金计提状态与比例或金额不一致"
            ));
        }
        return issues;
    }

    private Issue issue(
            String type,
            CommissionMonthlyAccrualFact fact,
            String message
    ) {
        return new Issue(
                type,
                fact.getOrderNo(),
                fact.getVillageId(),
                message
        );
    }

    private Summary totals(List<Summary> villages) {
        long accrualCount = 0;
        long calculatedCount = 0;
        long rateUnconfiguredCount = 0;
        BigDecimal commissionBase = BigDecimal.ZERO;
        BigDecimal accruedAmount = BigDecimal.ZERO;
        BigDecimal confirmedBaseReduction = BigDecimal.ZERO;
        BigDecimal confirmedAdjustment = BigDecimal.ZERO;
        long pendingAdjustmentCount = 0;
        long missingAccrualCount = 0;
        long issueCount = 0;
        for (Summary village : villages) {
            accrualCount += village.accrualCount();
            calculatedCount += village.calculatedCount();
            rateUnconfiguredCount += village.rateUnconfiguredCount();
            commissionBase = commissionBase.add(village.commissionBase());
            accruedAmount = accruedAmount.add(
                    village.accruedCommissionAmount()
            );
            confirmedBaseReduction = confirmedBaseReduction.add(
                    village.confirmedBaseReduction()
            );
            confirmedAdjustment = confirmedAdjustment.add(
                    village.confirmedAdjustmentAmount()
            );
            pendingAdjustmentCount += village.pendingAdjustmentCount();
            missingAccrualCount += village.missingAccrualCount();
            issueCount += village.issueCount();
        }
        return new Summary(
                null,
                accrualCount,
                calculatedCount,
                rateUnconfiguredCount,
                commissionBase,
                accruedAmount,
                confirmedBaseReduction,
                confirmedAdjustment,
                pendingAdjustmentCount,
                missingAccrualCount,
                issueCount
        );
    }

    private BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public record MonthlyReconciliationView(
            String month,
            LocalDateTime fromInclusive,
            LocalDateTime toExclusive,
            Long requestedVillageId,
            boolean allVillages,
            List<Long> effectiveVillageIds,
            String effectiveScope,
            boolean balanced,
            Summary totals,
            List<Summary> villages,
            List<Issue> issues,
            boolean issuesTruncated,
            String message
    ) {
    }

    public record Summary(
            Long villageId,
            long accrualCount,
            long calculatedCount,
            long rateUnconfiguredCount,
            BigDecimal commissionBase,
            BigDecimal accruedCommissionAmount,
            BigDecimal confirmedBaseReduction,
            BigDecimal confirmedAdjustmentAmount,
            long pendingAdjustmentCount,
            long missingAccrualCount,
            long issueCount
    ) {
    }

    public record Issue(
            String issueType,
            String orderNo,
            Long villageId,
            String message
    ) {
    }

    private static final class MutableSummary {
        private long accrualCount;
        private long calculatedCount;
        private long rateUnconfiguredCount;
        private BigDecimal commissionBase = BigDecimal.ZERO;
        private BigDecimal accruedCommissionAmount = BigDecimal.ZERO;
        private BigDecimal confirmedBaseReduction = BigDecimal.ZERO;
        private BigDecimal confirmedAdjustmentAmount = BigDecimal.ZERO;
        private long pendingAdjustmentCount;
        private long missingAccrualCount;
        private long issueCount;

        private void addFact(CommissionMonthlyAccrualFact fact) {
            accrualCount++;
            if ("CALCULATED".equals(fact.getAccrualStatus())) {
                calculatedCount++;
            } else if ("RATE_UNCONFIGURED".equals(fact.getAccrualStatus())) {
                rateUnconfiguredCount++;
            }
            commissionBase = commissionBase.add(
                    value(fact.getCommissionBase())
            );
            accruedCommissionAmount = accruedCommissionAmount.add(
                    value(fact.getAccruedCommissionAmount())
            );
            confirmedBaseReduction = confirmedBaseReduction.add(
                    value(fact.getConfirmedBaseReduction())
            );
            confirmedAdjustmentAmount = confirmedAdjustmentAmount.add(
                    value(fact.getConfirmedAdjustmentAmount())
            );
            pendingAdjustmentCount += fact.getPendingAdjustmentCount() == null
                    ? 0 : fact.getPendingAdjustmentCount();
        }

        private Summary view(Long villageId) {
            return new Summary(
                    villageId,
                    accrualCount,
                    calculatedCount,
                    rateUnconfiguredCount,
                    commissionBase,
                    accruedCommissionAmount,
                    confirmedBaseReduction,
                    confirmedAdjustmentAmount,
                    pendingAdjustmentCount,
                    missingAccrualCount,
                    issueCount
            );
        }

        private static BigDecimal value(BigDecimal value) {
            return value == null ? BigDecimal.ZERO : value;
        }
    }
}
