package com.yunshangdongshi.infrastructure.idempotency;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface IdempotencyMapper {
    @Insert("""
            INSERT IGNORE INTO idempotency_record(
                scope, principal_id, command_type, idempotency_key,
                request_hash, status, expires_at
            ) VALUES (
                #{scope}, #{principalId}, #{commandType}, #{idempotencyKey},
                #{requestHash}, 'PENDING', #{expiresAt}
            )
            """)
    int insertPending(
            @Param("scope") String scope,
            @Param("principalId") long principalId,
            @Param("commandType") String commandType,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("requestHash") String requestHash,
            @Param("expiresAt") LocalDateTime expiresAt
    );

    @Select("""
            SELECT id, request_hash, status
            FROM idempotency_record
            WHERE scope = #{scope}
              AND principal_id = #{principalId}
              AND command_type = #{commandType}
              AND idempotency_key = #{idempotencyKey}
            """)
    IdempotencyRecord select(
            @Param("scope") String scope,
            @Param("principalId") long principalId,
            @Param("commandType") String commandType,
            @Param("idempotencyKey") String idempotencyKey
    );

    @Update("""
            UPDATE idempotency_record
            SET status = 'COMPLETED',
                response_code = 'SUCCESS',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'PENDING'
            """)
    int markCompleted(@Param("id") long id);
}
