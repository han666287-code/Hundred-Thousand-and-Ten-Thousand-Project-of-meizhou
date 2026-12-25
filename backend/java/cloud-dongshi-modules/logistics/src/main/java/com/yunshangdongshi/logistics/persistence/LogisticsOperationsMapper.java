package com.yunshangdongshi.logistics.persistence;

import com.yunshangdongshi.logistics.domain.LogisticsExceptionRecord;
import com.yunshangdongshi.logistics.domain.LogisticsUrgeRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.time.LocalDateTime;

public interface LogisticsOperationsMapper {
    @Insert("""
            INSERT INTO logistics_exception(
                exception_no, order_no, package_no, village_id, exception_type,
                description, status, reported_by
            ) VALUES (
                #{exceptionNo}, #{orderNo}, #{packageNo}, #{villageId}, #{exceptionType},
                #{description}, 'OPEN', #{reportedBy}
            )
            """)
    int insertException(LogisticsExceptionRecord record);

    @Select("""
            SELECT id, exception_no, order_no, package_no, village_id, exception_type,
                   description, status, reported_by, handled_by, handling_note,
                   created_at, updated_at, resolved_at
            FROM logistics_exception WHERE exception_no = #{exceptionNo}
            """)
    LogisticsExceptionRecord selectException(@Param("exceptionNo") String exceptionNo);

    @Select("""
            SELECT COUNT(*) FROM logistics_exception
            WHERE package_no = #{packageNo} AND exception_type = #{exceptionType} AND status = 'OPEN'
            """)
    int countOpenException(@Param("packageNo") String packageNo, @Param("exceptionType") String exceptionType);

    @Select("""
            SELECT id, exception_no, order_no, package_no, village_id, exception_type,
                   description, status, reported_by, handled_by, handling_note,
                   created_at, updated_at, resolved_at
            FROM logistics_exception
            WHERE village_id = #{villageId}
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<LogisticsExceptionRecord> listExceptions(
            @Param("villageId") long villageId,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Update("""
            UPDATE logistics_exception
            SET status = 'RESOLVED', handled_by = #{handledBy}, handling_note = #{note},
                resolved_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP
            WHERE exception_no = #{exceptionNo} AND status = 'OPEN'
            """)
    int resolveException(
            @Param("exceptionNo") String exceptionNo,
            @Param("handledBy") long handledBy,
            @Param("note") String note
    );

    @Insert("""
            INSERT INTO logistics_urge(
                urge_no, order_no, package_no, village_id, user_id,
                logistics_status, status
            ) VALUES (
                #{urgeNo}, #{orderNo}, #{packageNo}, #{villageId}, #{userId},
                #{logisticsStatus}, 'PENDING'
            )
            """)
    int insertUrge(LogisticsUrgeRecord record);

    @Select("""
            SELECT MAX(created_at)
            FROM logistics_urge
            WHERE user_id = #{userId} AND order_no = #{orderNo}
            """)
    LocalDateTime selectLatestUrgeAt(
            @Param("userId") long userId,
            @Param("orderNo") String orderNo
    );

    @Select("""
            SELECT id, urge_no, order_no, package_no, village_id, user_id,
                   logistics_status, status, handled_by, handling_note, created_at, handled_at
            FROM logistics_urge WHERE urge_no = #{urgeNo}
            """)
    LogisticsUrgeRecord selectUrge(@Param("urgeNo") String urgeNo);

    @Select("""
            SELECT id, urge_no, order_no, package_no, village_id, user_id,
                   logistics_status, status, handled_by, handling_note, created_at, handled_at
            FROM logistics_urge
            WHERE village_id = #{villageId}
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<LogisticsUrgeRecord> listUrges(
            @Param("villageId") long villageId,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Update("""
            UPDATE logistics_urge
            SET status = 'HANDLED', handled_by = #{handledBy}, handling_note = #{note},
                handled_at = CURRENT_TIMESTAMP
            WHERE urge_no = #{urgeNo} AND status = 'PENDING'
            """)
    int handleUrge(
            @Param("urgeNo") String urgeNo,
            @Param("handledBy") long handledBy,
            @Param("note") String note
    );
}
