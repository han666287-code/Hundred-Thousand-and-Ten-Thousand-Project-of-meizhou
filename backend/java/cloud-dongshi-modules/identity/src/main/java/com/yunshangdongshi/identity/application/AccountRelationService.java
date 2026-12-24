package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.persistence.AccountRelationMapper;
import com.yunshangdongshi.identity.persistence.IdentityUserMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class AccountRelationService {
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "TEACHER_LINK", "TEACHER_MIGRATION"
    );

    private final AccountRelationMapper mapper;
    private final IdentityUserMapper userMapper;
    private final PermissionService permissionService;

    public AccountRelationService(
            AccountRelationMapper mapper,
            IdentityUserMapper userMapper,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.userMapper = userMapper;
        this.permissionService = permissionService;
    }

    @Transactional
    public String relate(long operatorId, long sourceUserId, long targetUserId, String type, String reason) {
        permissionService.requireAccess(operatorId, "user:manage", null, null, null);
        if (sourceUserId == targetUserId || !ALLOWED_TYPES.contains(type)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "账号关系参数不合法");
        }
        if (userMapper.selectById(sourceUserId) == null || userMapper.selectById(targetUserId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (mapper.countActive(sourceUserId, targetUserId, type) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "账号关系已存在");
        }
        String relationNo = "REL-" + UUID.randomUUID();
        mapper.insert(sourceUserId, targetUserId, type, relationNo, reason, operatorId);
        return relationNo;
    }
}
