package com.yunshangdongshi.organization.persistence;

import com.yunshangdongshi.organization.domain.OrganizationRecord;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface OrganizationMapper {
    @Select("""
            SELECT id, organization_code, organization_name,
                   organization_type, parent_id, status
            FROM sys_organization
            ORDER BY id
            """)
    List<OrganizationRecord> selectAll();
}
