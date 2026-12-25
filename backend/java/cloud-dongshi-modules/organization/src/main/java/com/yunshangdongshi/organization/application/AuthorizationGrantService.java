package com.yunshangdongshi.organization.application;

import com.yunshangdongshi.organization.persistence.AuthorizationGrantMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthorizationGrantService {
    private final AuthorizationGrantMapper mapper;

    public AuthorizationGrantService(AuthorizationGrantMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public void grantVillageRole(
            long userId,
            long roleId,
            long villageId,
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo,
            long grantedBy
    ) {
        Long userRoleId = mapper.selectUserRoleId(userId, roleId);
        if (userRoleId == null) {
            mapper.insertUserRole(
                    userId, roleId, grantedBy, effectiveFrom
            );
        } else {
            mapper.activateUserRole(
                    userRoleId, grantedBy, effectiveFrom
            );
        }
        mapper.expireVillageScopes(userId, villageId, effectiveFrom);
        mapper.insertVillageScope(
                userId, villageId, effectiveFrom, effectiveTo
        );
    }

    @Transactional
    public void expireVillageScope(
            long userId,
            long villageId,
            LocalDateTime effectiveTo
    ) {
        mapper.expireVillageScopes(userId, villageId, effectiveTo);
    }
}
