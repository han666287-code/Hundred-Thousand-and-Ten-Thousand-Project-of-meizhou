package com.yunshangdongshi.wallet.persistence;

import com.yunshangdongshi.wallet.domain.WalletExceptionRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface TeacherWalletExceptionMapper {
    @Insert("""
            INSERT IGNORE INTO teacher_wallet_exception(
                exception_no, business_type, business_no, organization_id,
                teacher_id, amount, exception_code, message, status
            ) VALUES (
                #{exceptionNo}, #{businessType}, #{businessNo}, #{organizationId},
                #{teacherId}, #{amount}, #{exceptionCode}, #{message}, 'OPEN'
            )
            """)
    int insert(
            @Param("exceptionNo") String exceptionNo,
            @Param("businessType") String businessType,
            @Param("businessNo") String businessNo,
            @Param("organizationId") long organizationId,
            @Param("teacherId") Long teacherId,
            @Param("amount") BigDecimal amount,
            @Param("exceptionCode") String exceptionCode,
            @Param("message") String message
    );

    @Select("""
            SELECT id, exception_no, business_type, business_no, organization_id,
                   teacher_id, amount, exception_code, message,
                   status, resolution, resolved_by, created_at, resolved_at
            FROM teacher_wallet_exception
            WHERE organization_id = #{organizationId}
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<WalletExceptionRecord> list(
            @Param("organizationId") long organizationId,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Select("""
            SELECT id, exception_no, business_type, business_no, organization_id,
                   teacher_id, amount, exception_code, message,
                   status, resolution, resolved_by, created_at, resolved_at
            FROM teacher_wallet_exception
            WHERE exception_no = #{exceptionNo}
            """)
    WalletExceptionRecord selectByExceptionNo(
            @Param("exceptionNo") String exceptionNo
    );

    @Update("""
            UPDATE teacher_wallet_exception
            SET status = 'RESOLVED', resolution = #{resolution},
                resolved_by = #{resolvedBy}, resolved_at = CURRENT_TIMESTAMP(3)
            WHERE exception_no = #{exceptionNo} AND status = 'OPEN'
            """)
    int resolve(
            @Param("exceptionNo") String exceptionNo,
            @Param("resolution") String resolution,
            @Param("resolvedBy") long resolvedBy
    );
}
