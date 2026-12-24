package com.yunshangdongshi.organization.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.domain.DataScopeRow;
import com.yunshangdongshi.organization.persistence.AccessQueryMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class PermissionService {
    private final AccessQueryMapper queryMapper;

    public PermissionService(AccessQueryMapper queryMapper) {
        this.queryMapper = queryMapper;
    }

    public List<String> permissionCodes(long userId) {
        return queryMapper.selectPermissionCodes(userId);
    }

    public boolean canAccess(
            long userId,
            String permissionCode,
            Long organizationId,
            Long villageId,
            Long ownerUserId
    ) {
        if (!permissionCodes(userId).contains(permissionCode)) {
            return false;
        }

        List<DataScopeRow> scopes = queryMapper.selectScopes(userId).stream()
                .filter(scope -> scope.getPermissionCode() == null
                        || scope.getPermissionCode().isBlank()
                        || permissionCode.equals(scope.getPermissionCode()))
                .toList();

        boolean denied = scopes.stream().anyMatch(scope ->
                "DENY".equals(scope.getEffect())
                        && scopeMatches(scope, userId, organizationId, villageId, ownerUserId));
        if (denied) {
            return false;
        }

        return scopes.stream().anyMatch(scope ->
                "ALLOW".equals(scope.getEffect())
                        && scopeMatches(scope, userId, organizationId, villageId, ownerUserId));
    }

    public void requireAccess(
            long userId,
            String permissionCode,
            Long organizationId,
            Long villageId,
            Long ownerUserId
    ) {
        if (!canAccess(userId, permissionCode, organizationId, villageId, ownerUserId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private boolean scopeMatches(
            DataScopeRow scope,
            long userId,
            Long organizationId,
            Long villageId,
            Long ownerUserId
    ) {
        return switch (scope.getScopeType()) {
            case "PLATFORM" -> true;
            case "ORGANIZATION" -> organizationId != null
                    && Objects.equals(scope.getTargetOrganizationId(), organizationId);
            case "VILLAGE" -> villageId != null
                    && Objects.equals(scope.getTargetVillageId(), villageId);
            case "SELF" -> ownerUserId != null
                    && ownerUserId == userId
                    && scope.getTargetVillageId() == null
                    && scope.getTargetOrganizationId() == null;
            default -> false;
        };
    }
}
