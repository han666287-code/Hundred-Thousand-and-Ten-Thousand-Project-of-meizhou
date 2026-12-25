package com.yunshangdongshi.village.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.organization.application.AuthorizationGrantService;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.village.domain.VillageManagerAssignmentRecord;
import com.yunshangdongshi.village.domain.VillageRecord;
import com.yunshangdongshi.village.persistence.VillageManagerAssignmentMapper;
import com.yunshangdongshi.village.persistence.VillageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class VillageManagerAssignmentService {
    public static final String MANAGE_PERMISSION =
            "village:manager:manage";
    private static final String MANAGER_ROLE_CODE = "VILLAGE_MANAGER";

    private final VillageManagerAssignmentMapper mapper;
    private final VillageMapper villageMapper;
    private final PermissionService permissionService;
    private final VillageOperationalAccessService operationalAccess;
    private final AuthorizationGrantService grantService;
    private final IdentityProfileService identityProfileService;
    private final AuditService auditService;
    private final Clock clock;

    public VillageManagerAssignmentService(
            VillageManagerAssignmentMapper mapper,
            VillageMapper villageMapper,
            PermissionService permissionService,
            VillageOperationalAccessService operationalAccess,
            AuthorizationGrantService grantService,
            IdentityProfileService identityProfileService,
            AuditService auditService,
            Clock clock
    ) {
        this.mapper = mapper;
        this.villageMapper = villageMapper;
        this.permissionService = permissionService;
        this.operationalAccess = operationalAccess;
        this.grantService = grantService;
        this.identityProfileService = identityProfileService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public VillageManagerAssignmentRecord assign(
            long operatorUserId,
            long villageId,
            AssignRequest request
    ) {
        VillageRecord village = requireVillage(villageId);
        requireManage(operatorUserId, village);
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "负责人参数不能为空");
        }
        String reason = requiredText(request.reason(), "变更原因", 500);
        LocalDateTime effectiveFrom = request.effectiveFrom() == null
                ? now() : request.effectiveFrom();
        LocalDateTime effectiveTo = request.effectiveTo();
        validatePeriod(effectiveFrom, effectiveTo);
        if (request.userId() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "负责人用户编号不合法");
        }
        return createAssignment(
                operatorUserId,
                village,
                request.userId(),
                effectiveFrom,
                effectiveTo,
                reason
        );
    }

    @Transactional
    public VillageManagerAssignmentRecord replace(
            long operatorUserId,
            String previousAssignmentNo,
            AssignRequest request
    ) {
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "负责人参数不能为空");
        }
        VillageManagerAssignmentRecord previous =
                mapper.selectByNoForUpdate(
                        requiredText(previousAssignmentNo, "原授权编号", 64)
                );
        if (previous == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        VillageRecord village = requireVillage(previous.villageId());
        requireManage(operatorUserId, village);
        if (!"ACTIVE".equals(previous.status())) {
            throw new BusinessException(ErrorCode.CONFLICT, "原负责人授权已失效");
        }
        String reason = requiredText(request.reason(), "变更原因", 500);
        LocalDateTime effectiveFrom = request.effectiveFrom() == null
                ? now() : request.effectiveFrom();
        LocalDateTime effectiveTo = request.effectiveTo();
        validatePeriod(effectiveFrom, effectiveTo);
        deactivate(
                previous,
                "REPLACED",
                effectiveFrom,
                operatorUserId
        );
        VillageManagerAssignmentRecord replacement = createAssignment(
                operatorUserId,
                village,
                request.userId(),
                effectiveFrom,
                effectiveTo,
                reason
        );
        auditService.record(
                operatorUserId,
                village.getOrganizationId(),
                village.getId(),
                "VILLAGE",
                "REPLACE_VILLAGE_MANAGER",
                "VILLAGE_MANAGER_ASSIGNMENT",
                replacement.assignmentNo(),
                "SUCCESS",
                replacementAuditReason(reason, previous.assignmentNo())
        );
        return replacement;
    }

    @Transactional
    public RevokeResult revoke(
            long operatorUserId,
            String assignmentNo,
            String reason
    ) {
        VillageManagerAssignmentRecord assignment =
                mapper.selectByNoForUpdate(
                        requiredText(assignmentNo, "授权编号", 64)
                );
        if (assignment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        VillageRecord village = requireVillage(assignment.villageId());
        requireManage(operatorUserId, village);
        if (!"ACTIVE".equals(assignment.status())) {
            return new RevokeResult(assignment, true);
        }
        String normalizedReason = requiredText(reason, "撤销原因", 500);
        LocalDateTime now = now();
        deactivate(
                assignment, "REVOKED", now, operatorUserId
        );
        auditService.record(
                operatorUserId,
                village.getOrganizationId(),
                village.getId(),
                "VILLAGE",
                "REVOKE_VILLAGE_MANAGER",
                "VILLAGE_MANAGER_ASSIGNMENT",
                assignment.assignmentNo(),
                "SUCCESS",
                normalizedReason
        );
        return new RevokeResult(
                mapper.selectByNo(assignment.assignmentNo()),
                false
        );
    }

    public List<VillageManagerAssignmentRecord> list(
            long operatorUserId,
            long villageId
    ) {
        VillageRecord village = requireVillage(villageId);
        boolean allowed =
                permissionService.canAccess(
                        operatorUserId,
                        MANAGE_PERMISSION,
                        village.getOrganizationId(),
                        villageId,
                        null
                )
                        || operationalAccess.canSupervise(
                        operatorUserId, villageId
                )
                        || operationalAccess.canOperate(
                        operatorUserId,
                        "village:operations:read",
                        villageId
                );
        if (!allowed) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return mapper.listByVillage(villageId);
    }

    private VillageManagerAssignmentRecord createAssignment(
            long operatorUserId,
            VillageRecord village,
            long userId,
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo,
            String reason
    ) {
        IdentityUser targetUser = identityProfileService.currentUser(userId);
        if (!"ACTIVE".equals(targetUser.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "负责人账号不可用");
        }
        Long roleId = permissionService.roleIdByCode(MANAGER_ROLE_CODE);
        if (roleId == null) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "村级负责人标准角色尚未配置"
            );
        }
        if (mapper.countOverlapping(
                village.getId(), userId, effectiveFrom, effectiveTo
        ) > 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "该用户在当前周期已有本村负责人授权"
            );
        }
        String assignmentNo = "VMA-" + UUID.randomUUID();
        mapper.insert(
                village.getId(),
                assignmentNo,
                userId,
                roleId,
                effectiveFrom,
                effectiveTo,
                operatorUserId,
                reason
        );
        grantService.grantVillageRole(
                userId,
                roleId,
                village.getId(),
                effectiveFrom,
                effectiveTo,
                operatorUserId
        );
        auditService.record(
                operatorUserId,
                village.getOrganizationId(),
                village.getId(),
                "VILLAGE",
                "ASSIGN_VILLAGE_MANAGER",
                "VILLAGE_MANAGER_ASSIGNMENT",
                assignmentNo,
                "SUCCESS",
                reason
        );
        return mapper.selectByNo(assignmentNo);
    }

    private void deactivate(
            VillageManagerAssignmentRecord assignment,
            String status,
            LocalDateTime effectiveTo,
            long operatorUserId
    ) {
        if (mapper.deactivate(
                assignment.assignmentNo(), status, effectiveTo
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "负责人授权状态已变化");
        }
        int remaining = mapper.countActiveAssignment(
                assignment.userId(),
                assignment.villageId(),
                effectiveTo
        );
        if (remaining == 0) {
            grantService.expireVillageScope(
                    assignment.userId(),
                    assignment.villageId(),
                    effectiveTo
            );
        }
    }

    private VillageRecord requireVillage(long villageId) {
        VillageRecord village = villageMapper.selectById(villageId);
        if (village == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return village;
    }

    private void requireManage(long userId, VillageRecord village) {
        permissionService.requireAccess(
                userId,
                MANAGE_PERMISSION,
                village.getOrganizationId(),
                village.getId(),
                null
        );
        if (!"ENABLED".equals(village.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "村庄未启用");
        }
    }

    private void validatePeriod(
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo
    ) {
        if (effectiveTo != null && !effectiveFrom.isBefore(effectiveTo)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "授权失效时间必须晚于生效时间"
            );
        }
    }

    private String requiredText(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "过长");
        }
        return normalized;
    }

    private String replacementAuditReason(
            String reason,
            String previousAssignmentNo
    ) {
        String suffix = ";previousAssignment=" + previousAssignmentNo;
        int maxReasonLength = 500 - suffix.length();
        String baseReason = reason.length() <= maxReasonLength
                ? reason
                : reason.substring(0, maxReasonLength);
        return baseReason + suffix;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock.withZone(ZoneOffset.UTC));
    }

    public record AssignRequest(
            long userId,
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo,
            String reason
    ) {
    }

    public record RevokeResult(
            VillageManagerAssignmentRecord assignment,
            boolean replayed
    ) {
    }
}
