package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.finance.domain.CommissionRuleRecord;
import com.yunshangdongshi.finance.domain.CommissionRuleVersionRecord;
import com.yunshangdongshi.finance.persistence.CommissionRuleMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class CommissionRuleService {
    private static final Pattern RULE_CODE =
            Pattern.compile("^[A-Z][A-Z0-9_]{0,63}$");

    private final PermissionService permissionService;
    private final CommissionRuleMapper mapper;
    private final AuditService auditService;

    public CommissionRuleService(
            PermissionService permissionService,
            CommissionRuleMapper mapper,
            AuditService auditService
    ) {
        this.permissionService = permissionService;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    @Transactional
    public CommissionRuleRecord createRule(
            long operatorUserId,
            RuleCreateRequest request
    ) {
        requireManage(operatorUserId);
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "佣金规则参数不能为空");
        }
        String code = required(request.ruleCode(), "规则编码", 64).toUpperCase();
        if (!RULE_CODE.matcher(code).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "规则编码格式不合法");
        }
        String name = required(request.ruleName(), "规则名称", 150);
        String scopeType = required(request.scopeType(), "范围类型", 24).toUpperCase();
        long scopeId;
        if ("PLATFORM".equals(scopeType)) {
            scopeId = 0L;
        } else if ("VILLAGE".equals(scopeType)) {
            if (request.scopeId() == null || request.scopeId() <= 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "村庄编号不能为空");
            }
            scopeId = request.scopeId();
        } else {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "佣金规则范围仅支持 PLATFORM 或 VILLAGE"
            );
        }
        if (mapper.selectRuleByCode(code) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "佣金规则编码已存在");
        }
        if (mapper.selectRuleByScope(scopeType, scopeId) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "该范围已存在佣金规则");
        }
        try {
            mapper.insertRule(code, name, scopeType, scopeId, operatorUserId);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.CONFLICT, "佣金规则编码或范围已存在");
        }
        auditService.record(
                operatorUserId,
                null,
                "VILLAGE".equals(scopeType) ? scopeId : null,
                "FINANCE",
                "CREATE_COMMISSION_RULE",
                "COMMISSION_RULE",
                code,
                "SUCCESS",
                scopeType + ":" + scopeId
        );
        return mapper.selectRuleByCode(code);
    }

    @Transactional
    public CommissionRuleVersionRecord createVersion(
            long operatorUserId,
            String ruleCode,
            VersionCreateRequest request
    ) {
        requireManage(operatorUserId);
        CommissionRuleRecord rule = requireRuleForUpdate(ruleCode);
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "佣金版本参数不能为空");
        }
        BigDecimal rate = rate(request.rate());
        if (request.effectiveFrom() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "生效时间不能为空");
        }
        if (request.effectiveTo() != null
                && !request.effectiveFrom().isBefore(request.effectiveTo())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "失效时间必须晚于生效时间");
        }
        String reason = required(request.reason(), "版本原因", 500);
        int versionNo = mapper.selectMaxVersion(rule.id()) + 1;
        mapper.insertVersion(
                rule.id(),
                versionNo,
                rate,
                request.effectiveFrom(),
                request.effectiveTo(),
                reason,
                operatorUserId
        );
        auditService.record(
                operatorUserId,
                null,
                "VILLAGE".equals(rule.scopeType()) ? rule.scopeId() : null,
                "FINANCE",
                "CREATE_COMMISSION_VERSION",
                "COMMISSION_RULE_VERSION",
                ruleCode + ":" + versionNo,
                "SUCCESS",
                reason
        );
        return mapper.selectVersion(rule.id(), versionNo);
    }

    @Transactional
    public CommissionRuleVersionRecord activateVersion(
            long operatorUserId,
            String ruleCode,
            int versionNo
    ) {
        requireManage(operatorUserId);
        CommissionRuleRecord rule = requireRuleForUpdate(ruleCode);
        CommissionRuleVersionRecord version = mapper.selectVersion(rule.id(), versionNo);
        if (version == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"DRAFT".equals(version.status())) {
            if ("ACTIVE".equals(version.status())) {
                return version;
            }
            throw new BusinessException(ErrorCode.CONFLICT, "佣金版本状态不可激活");
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (version.effectiveFrom().isAfter(now)) {
            throw new BusinessException(ErrorCode.CONFLICT, "尚未到生效时间");
        }
        if (version.effectiveTo() != null && !version.effectiveTo().isAfter(now)) {
            throw new BusinessException(ErrorCode.CONFLICT, "佣金版本已过有效期");
        }
        mapper.retireActiveVersions(rule.id());
        if (mapper.activateVersion(version.id(), operatorUserId) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "佣金版本激活失败");
        }
        auditService.record(
                operatorUserId,
                null,
                "VILLAGE".equals(rule.scopeType()) ? rule.scopeId() : null,
                "FINANCE",
                "ACTIVATE_COMMISSION_VERSION",
                "COMMISSION_RULE_VERSION",
                ruleCode + ":" + versionNo,
                "SUCCESS",
                version.reason()
        );
        return mapper.selectVersion(rule.id(), versionNo);
    }

    public List<RuleView> list(long operatorUserId) {
        requireRead(operatorUserId);
        return mapper.listRules().stream()
                .map(rule -> new RuleView(
                        rule, mapper.listVersions(rule.id())
                ))
                .toList();
    }

    private BigDecimal rate(BigDecimal value) {
        if (value == null || value.signum() < 0
                || value.compareTo(BigDecimal.ONE) > 0
                || value.scale() > 8) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "佣金比例必须在 0 到 1 之间且最多八位小数"
            );
        }
        return value.setScale(8, java.math.RoundingMode.UNNECESSARY);
    }

    private CommissionRuleRecord requireRule(String ruleCode) {
        String code = required(ruleCode, "规则编码", 64).toUpperCase();
        CommissionRuleRecord rule = mapper.selectRuleByCode(code);
        if (rule == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return rule;
    }

    private CommissionRuleRecord requireRuleForUpdate(String ruleCode) {
        String code = required(ruleCode, "规则编码", 64).toUpperCase();
        CommissionRuleRecord rule = mapper.selectRuleByCodeForUpdate(code);
        if (rule == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return rule;
    }

    private void requireManage(long userId) {
        permissionService.requireAccess(
                userId, "finance:commission:manage", null, null, null
        );
    }

    private void requireRead(long userId) {
        permissionService.requireAccess(
                userId, "finance:commission:read", null, null, null
        );
    }

    private String required(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "过长");
        }
        return normalized;
    }

    public record RuleCreateRequest(
            String ruleCode,
            String ruleName,
            String scopeType,
            Long scopeId
    ) {
    }

    public record VersionCreateRequest(
            BigDecimal rate,
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo,
            String reason
    ) {
    }

    public record RuleView(
            CommissionRuleRecord rule,
            List<CommissionRuleVersionRecord> versions
    ) {
    }
}
