package com.yunshangdongshi.organization.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.domain.OrganizationRecord;
import com.yunshangdongshi.organization.persistence.OrganizationMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrganizationDirectoryService {
    private final OrganizationMapper mapper;
    private final PermissionService permissionService;

    public OrganizationDirectoryService(
            OrganizationMapper mapper,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
    }

    public List<OrganizationRecord> list(long operatorUserId) {
        if (!permissionService.permissionCodes(operatorUserId)
                .contains("organization:read")) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return mapper.selectAll().stream()
                .filter(organization -> permissionService.canAccess(
                        operatorUserId,
                        "organization:read",
                        organization.id(),
                        null,
                        null
                ))
                .toList();
    }
}
