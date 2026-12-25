package com.yunshangdongshi.identity.persistence;

import com.yunshangdongshi.identity.domain.TeacherImportBatch;
import com.yunshangdongshi.identity.domain.TeacherImportRow;
import com.yunshangdongshi.identity.domain.TeacherIdentityRecord;
import com.yunshangdongshi.identity.domain.TeacherProfile;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface TeacherImportMapper {
    @Insert("""
            INSERT INTO identity_teacher_import_batch(
                batch_no, organization_id, import_type, file_sha256, idempotency_key,
                status, total_rows, valid_rows, invalid_rows, created_by
            ) VALUES (
                #{batchNo}, #{organizationId}, 'PRECREATE', #{fileSha256}, #{idempotencyKey},
                'PREVIEWED', #{totalRows}, #{validRows}, #{invalidRows}, #{createdBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "batch.id")
    int insertBatch(@Param("batch") TeacherImportBatch batch, @Param("createdBy") long createdBy);

    @Select("""
            SELECT id, batch_no, organization_id, file_sha256, idempotency_key,
                   status, total_rows, valid_rows, invalid_rows
            FROM identity_teacher_import_batch
            WHERE idempotency_key = #{idempotencyKey}
            """)
    TeacherImportBatch selectByIdempotencyKey(@Param("idempotencyKey") String idempotencyKey);

    @Select("""
            SELECT id, batch_no, organization_id, file_sha256, idempotency_key,
                   status, total_rows, valid_rows, invalid_rows
            FROM identity_teacher_import_batch
            WHERE batch_no = #{batchNo}
            """)
    TeacherImportBatch selectByBatchNo(@Param("batchNo") String batchNo);

    @Insert("""
            INSERT INTO identity_teacher_import_row(
                batch_id, sheet_row_number, teacher_no, teacher_name, mobile_hash, mobile_last4,
                validation_status, validation_code, validation_message
            ) VALUES (
                #{batchId}, #{rowNumber}, #{teacherNo}, #{teacherName}, #{mobileHash}, #{mobileLast4},
                #{validationStatus}, #{validationCode}, #{validationMessage}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRow(TeacherImportRow row);

    @Select("""
            SELECT id, batch_id, sheet_row_number AS row_number, teacher_no, teacher_name, mobile_hash,
                   mobile_last4, validation_status, validation_code, validation_message,
                   result_teacher_id
            FROM identity_teacher_import_row
            WHERE batch_id = #{batchId}
            ORDER BY sheet_row_number
            """)
    List<TeacherImportRow> selectRows(@Param("batchId") long batchId);

    @Insert("""
            INSERT INTO identity_teacher_profile(
                teacher_no, organization_id, prebuilt_name, mobile_hash, status
            ) VALUES (
                #{teacherNo}, #{organizationId}, #{prebuiltName}, #{mobileHash}, #{status}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertTeacher(TeacherProfile teacher);

    @Update("""
            UPDATE identity_teacher_import_row
            SET result_teacher_id = #{teacherId}
            WHERE id = #{rowId}
            """)
    int updateRowTeacher(@Param("rowId") long rowId, @Param("teacherId") long teacherId);

    @Update("""
            UPDATE identity_teacher_import_batch
            SET status = 'CONFIRMED', confirmed_by = #{userId},
                confirmed_at = UTC_TIMESTAMP(3), updated_at = UTC_TIMESTAMP(3)
            WHERE id = #{batchId} AND status = 'PREVIEWED'
            """)
    int confirmBatch(@Param("batchId") long batchId, @Param("userId") long userId);

    @Select("""
            SELECT COUNT(1) FROM identity_teacher_profile
            WHERE organization_id = #{organizationId}
              AND mobile_hash = #{mobileHash}
              AND status IN ('PENDING_ACTIVATION', 'ACTIVE')
            """)
    int countExistingTeacher(
            @Param("organizationId") long organizationId,
            @Param("mobileHash") String mobileHash
    );

    @Select("""
            SELECT id, teacher_no, user_id, organization_id, prebuilt_name, mobile_hash, status
            FROM identity_teacher_profile
            WHERE mobile_hash = #{mobileHash} AND status = 'PENDING_ACTIVATION'
            """)
    List<TeacherProfile> selectPendingByMobile(@Param("mobileHash") String mobileHash);

    @Update("""
            UPDATE identity_teacher_profile
            SET user_id = #{userId}, status = 'ACTIVE',
                activated_at = UTC_TIMESTAMP(3), updated_at = UTC_TIMESTAMP(3)
            WHERE id = #{teacherId} AND status = 'PENDING_ACTIVATION'
            """)
    int activate(@Param("teacherId") long teacherId, @Param("userId") long userId);

    @Select("""
            SELECT COUNT(1) FROM identity_teacher_profile
            WHERE user_id = #{userId} AND status <> 'CLOSED'
            """)
    int countByUser(@Param("userId") long userId);

    @Select("""
            SELECT id, user_id, organization_id, status, teacher_no, prebuilt_name
            FROM identity_teacher_profile
            WHERE id = #{teacherId}
            """)
    TeacherIdentityRecord selectIdentityById(@Param("teacherId") long teacherId);

    @Select("""
            SELECT id, user_id, organization_id, status, teacher_no, prebuilt_name
            FROM identity_teacher_profile
            WHERE user_id = #{userId} AND status = 'ACTIVE'
            ORDER BY id
            """)
    List<TeacherIdentityRecord> selectActiveIdentitiesByUser(
            @Param("userId") long userId
    );
}
