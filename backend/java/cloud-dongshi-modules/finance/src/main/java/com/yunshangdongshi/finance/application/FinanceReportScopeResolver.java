package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class FinanceReportScopeResolver {
    public static final String READ_PERMISSION = "finance:report:read";
    public static final String EXPORT_PERMISSION = "finance:report:export";
    public static final String COMMISSION_READ_PERMISSION =
            "finance:commission:read";

    private final PermissionService permissionService;

    public FinanceReportScopeResolver(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    public FinanceReportScope resolveRead(long userId, Long requestedVillageId) {
        return restrict(
                permissionService.villageAccessScope(userId, READ_PERMISSION),
                requestedVillageId
        );
    }

    public FinanceReportScope resolveExport(long userId, Long requestedVillageId) {
        PermissionService.VillageAccessScope read =
                permissionService.villageAccessScope(userId, READ_PERMISSION);
        PermissionService.VillageAccessScope export =
                permissionService.villageAccessScope(userId, EXPORT_PERMISSION);
        return restrict(intersect(read, export), requestedVillageId);
    }

    public FinanceReportScope resolveCommissionRead(
            long userId,
            Long requestedVillageId
    ) {
        return restrict(
                permissionService.villageAccessScope(
                        userId, COMMISSION_READ_PERMISSION
                ),
                requestedVillageId
        );
    }

    private FinanceReportScope restrict(
            PermissionService.VillageAccessScope access,
            Long requestedVillageId
    ) {
        if (requestedVillageId != null) {
            if (requestedVillageId <= 0
                    || access.deniedVillageIds().contains(requestedVillageId)
                    || (!access.allVillages()
                    && !access.allowedVillageIds().contains(requestedVillageId))) {
                throw new BusinessException(ErrorCode.FORBIDDEN);
            }
            return new FinanceReportScope(
                    access.allVillages(),
                    access.allowedVillageIds(),
                    access.deniedVillageIds(),
                    requestedVillageId
            );
        }
        if (!access.allVillages() && access.allowedVillageIds().isEmpty()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return new FinanceReportScope(
                access.allVillages(),
                access.allowedVillageIds(),
                access.deniedVillageIds(),
                null
        );
    }

    private PermissionService.VillageAccessScope intersect(
            PermissionService.VillageAccessScope left,
            PermissionService.VillageAccessScope right
    ) {
        Set<Long> denied = new LinkedHashSet<>(left.deniedVillageIds());
        denied.addAll(right.deniedVillageIds());
        boolean allVillages = left.allVillages() && right.allVillages();
        List<Long> allowed;
        if (allVillages) {
            allowed = List.of();
        } else if (left.allVillages()) {
            allowed = right.allowedVillageIds();
        } else if (right.allVillages()) {
            allowed = left.allowedVillageIds();
        } else {
            allowed = left.allowedVillageIds().stream()
                    .filter(right.allowedVillageIds()::contains)
                    .toList();
        }
        List<Long> effectiveAllowed = allowed.stream()
                .filter(villageId -> !denied.contains(villageId))
                .toList();
        return new PermissionService.VillageAccessScope(
                allVillages,
                allVillages ? List.of() : effectiveAllowed,
                List.copyOf(denied)
        );
    }
}
