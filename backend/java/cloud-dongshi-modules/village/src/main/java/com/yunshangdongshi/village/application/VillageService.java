package com.yunshangdongshi.village.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.village.domain.VillageRecord;
import com.yunshangdongshi.village.persistence.VillageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VillageService {
    private final VillageMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public VillageService(
            VillageMapper mapper,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    public List<VillageRecord> list(long userId, Long organizationId) {
        if (!permissionService.permissionCodes(userId)
                .contains("village:read")) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return mapper.selectByOrganization(organizationId).stream()
                .filter(village -> permissionService.canAccess(
                        userId,
                        "village:read",
                        village.getOrganizationId(),
                        village.getId(),
                        null
                ))
                .toList();
    }

    public VillageRecord findById(long villageId) {
        return mapper.selectById(villageId);
    }

    @Transactional
    public VillageRecord create(long userId, VillageRecord input) {
        permissionService.requireAccess(userId, "village:manage", input.getOrganizationId(), null, null);
        mapper.insert(input);
        auditService.record(
                userId, input.getOrganizationId(), input.getId(), "VILLAGE",
                "CREATE", "VILLAGE", String.valueOf(input.getId()), "SUCCESS", "创建村庄"
        );
        return input;
    }

    @Transactional
    public void changeStatus(long userId, long villageId, String status) {
        VillageRecord village = mapper.selectById(villageId);
        if (village == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!List.of("PENDING_REVIEW", "ENABLED", "DISABLED").contains(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "村庄状态不合法");
        }
        permissionService.requireAccess(
                userId, "village:manage", village.getOrganizationId(), villageId, null
        );
        if ("ENABLED".equals(status) && mapper.countApprovedLicense(villageId) == 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "营业执照尚未审核通过");
        }
        mapper.updateStatus(villageId, status);
        auditService.record(
                userId, village.getOrganizationId(), villageId, "VILLAGE",
                "CHANGE_STATUS", "VILLAGE", String.valueOf(villageId), "SUCCESS", status
        );
    }

    @Transactional
    public void submitLicense(long userId, long villageId, Long fileId) {
        VillageRecord village = mapper.selectById(villageId);
        if (village == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(
                userId, "village:manage", village.getOrganizationId(), villageId, null
        );
        mapper.insertLicense(villageId, fileId);
        auditService.record(
                userId, village.getOrganizationId(), villageId, "VILLAGE",
                "SUBMIT_LICENSE", "VILLAGE_LICENSE", String.valueOf(villageId), "SUCCESS", null
        );
    }

    @Transactional
    public void reviewLicense(long userId, long villageId, boolean approved, String reason) {
        VillageRecord village = mapper.selectById(villageId);
        if (village == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(
                userId, "village:manage", village.getOrganizationId(), villageId, null
        );
        String status = approved ? "APPROVED" : "REJECTED";
        mapper.reviewLatestLicense(villageId, status, userId, reason);
        auditService.record(
                userId, village.getOrganizationId(), villageId, "VILLAGE",
                "REVIEW_LICENSE", "VILLAGE_LICENSE", String.valueOf(villageId), "SUCCESS", status
        );
    }
}
