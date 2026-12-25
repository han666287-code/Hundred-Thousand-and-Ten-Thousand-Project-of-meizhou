package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.finance.domain.FinanceOrderFact;
import com.yunshangdongshi.finance.persistence.FinanceReportMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Function;

@Service
public class FinanceReportQueryService {
    public static final String QUERY_VERSION = "ORDER_FACT_V1";

    private final FinanceReportMapper mapper;
    private final FinanceReportScopeResolver scopeResolver;
    private final int maxRows;

    public FinanceReportQueryService(
            FinanceReportMapper mapper,
            FinanceReportScopeResolver scopeResolver,
            @Value("${app.finance.report.max-rows:50000}") int maxRows
    ) {
        this.mapper = mapper;
        this.scopeResolver = scopeResolver;
        this.maxRows = Math.max(1, Math.min(maxRows, 1_000_000));
    }

    public FinanceReportView report(long operatorUserId, FinanceReportQuery request) {
        validate(request);
        validatePaging(request.page(), request.pageSize());
        FinanceReportScope scope =
                scopeResolver.resolveRead(operatorUserId, request.villageId());
        FinanceReportDataset dataset = load(scope, request);
        long offsetLong = (long) (request.page() - 1) * request.pageSize();
        int offset = (int) Math.min(offsetLong, dataset.rows().size());
        int end = Math.min(offset + request.pageSize(), dataset.rows().size());
        return new FinanceReportView(
                request.fromInclusive(),
                request.toExclusive(),
                request.villageId(),
                scope.allVillages(),
                scope.effectiveVillageIds(),
                scope.effectiveDescription(),
                request.page(),
                request.pageSize(),
                dataset.rows().size(),
                end - offset,
                dataset.summary(),
                dataset.rows().subList(offset, end)
        );
    }

    public FinanceReportDataset loadForExport(
            long operatorUserId,
            FinanceReportQuery request
    ) {
        validate(request);
        FinanceReportScope scope =
                scopeResolver.resolveExport(operatorUserId, request.villageId());
        return load(scope, request);
    }

    private FinanceReportDataset load(
            FinanceReportScope scope,
            FinanceReportQuery request
    ) {
        List<FinanceOrderFact> facts = mapper.selectOrderFacts(
                utc(request.fromInclusive()),
                utc(request.toExclusive()),
                scope.requestedVillageId(),
                scope.allVillages(),
                scope.allowedVillageIds(),
                scope.deniedVillageIds(),
                maxRows + 1
        );
        if (facts.size() > maxRows) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "财务事实记录超过单次查询上限，请缩小时间范围"
            );
        }
        List<FinanceReportRowView> rows = facts.stream()
                .map(this::row)
                .toList();
        return new FinanceReportDataset(
                scope,
                rows,
                summarize(facts)
        );
    }

    private FinanceReportRowView row(FinanceOrderFact fact) {
        return new FinanceReportRowView(
                fact.getOrderNo(),
                fact.getVillageId(),
                fact.getOrderStatus(),
                fact.getPaymentStatus(),
                fact.getDeliveryStatus(),
                fact.getCreatedAt(),
                fact.getPaidAt(),
                fact.getGoodsAmount(),
                fact.getFreightAmount(),
                fact.getOrderPayableAmount(),
                fact.getPaidAmount(),
                fact.getPaidWechatAmount(),
                fact.getPaidVirtualAmount(),
                fact.getRefundAmount(),
                fact.getRefundWechatAmount(),
                fact.getRefundVirtualAmount(),
                fact.getAccrualStatus(),
                fact.getCommissionRate(),
                fact.getCommissionBase(),
                fact.getAccruedCommissionAmount(),
                fact.getConfirmedCommissionAdjustmentAmount(),
                fact.getPendingCommissionAdjustmentCount()
        );
    }

    private FinanceReportSummary summarize(List<FinanceOrderFact> facts) {
        long paidOrderCount = facts.stream()
                .filter(fact -> fact.getPaidAmount() != null
                        && fact.getPaidAmount().signum() > 0)
                .count();
        return new FinanceReportSummary(
                facts.size(),
                paidOrderCount,
                sum(facts, FinanceOrderFact::getGoodsAmount),
                sum(facts, FinanceOrderFact::getFreightAmount),
                sum(facts, FinanceOrderFact::getOrderPayableAmount),
                sum(facts, FinanceOrderFact::getPaidAmount),
                sum(facts, FinanceOrderFact::getPaidWechatAmount),
                sum(facts, FinanceOrderFact::getPaidVirtualAmount),
                sum(facts, FinanceOrderFact::getRefundAmount),
                sum(facts, FinanceOrderFact::getRefundWechatAmount),
                sum(facts, FinanceOrderFact::getRefundVirtualAmount),
                sum(facts, FinanceOrderFact::getCommissionBase),
                sum(facts, FinanceOrderFact::getAccruedCommissionAmount),
                sum(facts, FinanceOrderFact::getConfirmedCommissionAdjustmentAmount),
                facts.stream().mapToLong(fact ->
                        fact.getPendingCommissionAdjustmentCount() == null
                                ? 0L : fact.getPendingCommissionAdjustmentCount()
                ).sum()
        );
    }

    private BigDecimal sum(
            List<FinanceOrderFact> facts,
            Function<FinanceOrderFact, BigDecimal> getter
    ) {
        return facts.stream()
                .map(getter)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void validate(FinanceReportQuery request) {
        if (request == null || request.fromInclusive() == null
                || request.toExclusive() == null
                || !request.fromInclusive().isBefore(request.toExclusive())) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "查询时间范围不合法"
            );
        }
        if (request.villageId() != null && request.villageId() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "村庄编号不合法");
        }
    }

    private void validatePaging(int page, int pageSize) {
        if (page < 1 || pageSize < 1 || pageSize > 200) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "分页参数不合法"
            );
        }
    }

    private LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    public record FinanceReportQuery(
            Instant fromInclusive,
            Instant toExclusive,
            Long villageId,
            int page,
            int pageSize
    ) {
    }

    public record FinanceReportSummary(
            long orderCount,
            long paidOrderCount,
            BigDecimal goodsAmount,
            BigDecimal freightAmount,
            BigDecimal orderPayableAmount,
            BigDecimal paidAmount,
            BigDecimal paidWechatAmount,
            BigDecimal paidVirtualAmount,
            BigDecimal refundAmount,
            BigDecimal refundWechatAmount,
            BigDecimal refundVirtualAmount,
            BigDecimal commissionBase,
            BigDecimal accruedCommissionAmount,
            BigDecimal confirmedCommissionAdjustmentAmount,
            long pendingCommissionAdjustmentCount
    ) {
    }

    public record FinanceReportRowView(
            String orderNo,
            Long villageId,
            String orderStatus,
            String paymentStatus,
            String deliveryStatus,
            LocalDateTime createdAt,
            LocalDateTime paidAt,
            BigDecimal goodsAmount,
            BigDecimal freightAmount,
            BigDecimal orderPayableAmount,
            BigDecimal paidAmount,
            BigDecimal paidWechatAmount,
            BigDecimal paidVirtualAmount,
            BigDecimal refundAmount,
            BigDecimal refundWechatAmount,
            BigDecimal refundVirtualAmount,
            String accrualStatus,
            BigDecimal commissionRate,
            BigDecimal commissionBase,
            BigDecimal accruedCommissionAmount,
            BigDecimal confirmedCommissionAdjustmentAmount,
            Long pendingCommissionAdjustmentCount
    ) {
    }

    public record FinanceReportView(
            Instant fromInclusive,
            Instant toExclusive,
            Long requestedVillageId,
            boolean allVillages,
            List<Long> effectiveVillageIds,
            String effectiveScope,
            int page,
            int pageSize,
            int totalRows,
            int returnedRows,
            FinanceReportSummary summary,
            List<FinanceReportRowView> rows
    ) {
    }

    public record FinanceReportDataset(
            FinanceReportScope scope,
            List<FinanceReportRowView> rows,
            FinanceReportSummary summary
    ) {
    }
}
