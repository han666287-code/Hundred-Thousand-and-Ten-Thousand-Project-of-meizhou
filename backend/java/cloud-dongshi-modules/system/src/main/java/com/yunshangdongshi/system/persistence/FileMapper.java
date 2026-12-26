package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.FileMetadataRecord;
import com.yunshangdongshi.system.domain.FileSessionRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface FileMapper {
    @Insert("""
            INSERT INTO file_upload_session(
                upload_no, object_key, original_name, expected_mime, expected_size,
                owner_user_id, organization_id, village_id, business_type, business_id,
                status, expires_at
            ) VALUES (
                #{uploadNo}, #{objectKey}, #{originalName}, #{expectedMime}, #{expectedSize},
                #{ownerUserId}, #{organizationId}, #{villageId}, #{businessType}, #{businessId},
                'PENDING', #{expiresAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSession(FileSessionRecord session);

    @Select("""
            SELECT id, upload_no, object_key, original_name, expected_mime, expected_size,
                   owner_user_id, organization_id, village_id, business_type, business_id,
                   status, expires_at
            FROM file_upload_session WHERE upload_no = #{uploadNo}
            """)
    FileSessionRecord selectSession(@Param("uploadNo") String uploadNo);

    @Update("""
            UPDATE file_upload_session
            SET status = #{status}, updated_at = UTC_TIMESTAMP(3)
            WHERE upload_no = #{uploadNo}
            """)
    int updateSessionStatus(@Param("uploadNo") String uploadNo, @Param("status") String status);

    @Insert("""
            INSERT INTO file_metadata(
                file_no, object_key, original_name, mime_type, size_bytes, sha256,
                owner_user_id, organization_id, village_id, business_type, business_id,
                sensitivity, scan_status, scan_message, status
            ) VALUES (
                #{fileNo}, #{objectKey}, #{originalName}, #{mimeType}, #{sizeBytes}, #{sha256},
                #{ownerUserId}, #{organizationId}, #{villageId}, #{businessType}, #{businessId},
                #{sensitivity}, #{scanStatus}, #{scanMessage}, #{status}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertMetadata(FileMetadataRecord metadata);

    @Select("""
            SELECT id, file_no, object_key, original_name, mime_type, size_bytes, sha256,
                   owner_user_id, organization_id, village_id, business_type, business_id,
                   sensitivity, scan_status, scan_message, status
            FROM file_metadata WHERE file_no = #{fileNo}
            """)
    FileMetadataRecord selectMetadata(@Param("fileNo") String fileNo);

    @Update("""
            UPDATE file_metadata
            SET organization_id = #{organizationId},
                village_id = #{villageId},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE file_no = #{fileNo}
            """)
    int updateScope(
            @Param("fileNo") String fileNo,
            @Param("organizationId") Long organizationId,
            @Param("villageId") Long villageId
    );
}
