package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.ConfigRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ConfigMapper {
    @Select("""
            SELECT scope_type,
                   CASE WHEN scope_type = 'PLATFORM' THEN NULL ELSE scope_id END AS scope_id,
                   config_key, config_type, config_value, version
            FROM sys_config
            WHERE status = 'ACTIVE'
              AND (#{scopeType} IS NULL OR scope_type = #{scopeType})
              AND (#{scopeId} IS NULL OR scope_id = #{scopeId})
            ORDER BY config_key
            """)
    List<ConfigRecord> select(
            @Param("scopeType") String scopeType,
            @Param("scopeId") Long scopeId
    );

    @Insert("""
            INSERT INTO sys_config(
                scope_type, scope_id, config_key, config_type,
                config_value, version, status, updated_by
            ) VALUES (
                #{scopeType}, #{scopeId}, #{configKey}, #{configType},
                #{configValue}, 1, 'ACTIVE', #{updatedBy}
            )
            ON DUPLICATE KEY UPDATE
                config_type = VALUES(config_type),
                config_value = VALUES(config_value),
                version = version + 1,
                updated_by = VALUES(updated_by),
                updated_at = CURRENT_TIMESTAMP(3)
            """)
    int upsert(
            @Param("scopeType") String scopeType,
            @Param("scopeId") Long scopeId,
            @Param("configKey") String configKey,
            @Param("configType") String configType,
            @Param("configValue") String configValue,
            @Param("updatedBy") long updatedBy
    );
}
