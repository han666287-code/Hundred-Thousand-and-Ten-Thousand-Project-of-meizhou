package com.yunshangdongshi.village.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.village.domain.VillageRecord;
import com.yunshangdongshi.village.persistence.VillageManagerAssignmentMapper;
import com.yunshangdongshi.village.persistence.VillageMapper;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class VillageOperationalAccessService {
    public static final String SUPERVISION_PERMISSION =
            "village:supervision:read";

    private final PermissionService permissionService;
    private final VillageManagerAssignmentMapper assignmentMapper;
    private final VillageMapper villageMapper;
    private final Clock clock;

    public VillageOperationalAccessService(
            PermissionService permissionService,
            VillageManagerAssignmentMapper assignmentMapper,
            VillageMapper villageMapper,
            Clock clock
    ) {
        this.permissionService = permissionService;
        this.assignmentMapper = assignmentMapper;
        this.villageMapper = villageMapper;
        this.clock = clock;
    }

    public void requireOperate(
            long operatorUserId,
            String permissionCode,
            long villageId
    ) {
        if (!canOperate(operatorUserId, permissionCode, villageId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    public boolean canOperate(
            long operatorUserId,
            String permissionCode,
            long villageId
    ) {
        if (!permissionService.permissionCodes(operatorUserId)
                .contains(permissionCode)) {
            return false;
        }
        VillageRecord village = villageMapper.selectById(villageId);
        if (village == null || !"ENABLED".equals(village.getStatus())) {
            return false;
        }
        return assignmentMapper.countActiveAssignment(
                operatorUserId,
                villageId,
                LocalDateTime.now(clock.withZone(ZoneOffset.UTC))
        ) > 0;
    }

    public boolean canSupervise(long operatorUserId, long villageId) {
        return permissionService.canAccess(
                operatorUserId,
                SUPERVISION_PERMISSION,
                null,
                villageId,
                null
        );
    }

    public void requireSupervision(long operatorUserId, long villageId) {
        permissionService.requireAccess(
                operatorUserId,
                SUPERVISION_PERMISSION,
                null,
                villageId,
                null
        );
    }
}
