package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.identity.persistence.IdentityUserMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserDirectoryService {
    private final IdentityUserMapper mapper;
    private final PermissionService permissionService;

    public UserDirectoryService(
            IdentityUserMapper mapper,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
    }

    public List<UserOption> search(
            long operatorUserId,
            String keyword,
            int limit
    ) {
        permissionService.requireAccess(
                operatorUserId,
                "user:read",
                null,
                null,
                null
        );
        String normalized = keyword == null ? null : keyword.trim();
        if (normalized != null && normalized.isEmpty()) {
            normalized = null;
        }
        if (normalized != null && normalized.length() > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户检索条件过长");
        }
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        return mapper.searchActive(normalized, safeLimit).stream()
                .map(UserDirectoryService::toOption)
                .toList();
    }

    private static UserOption toOption(IdentityUser user) {
        return new UserOption(
                user.getId(),
                user.getUserNo(),
                user.getNickname(),
                user.getStatus()
        );
    }

    public record UserOption(
            Long id,
            String userNo,
            String nickname,
            String status
    ) {
    }
}
