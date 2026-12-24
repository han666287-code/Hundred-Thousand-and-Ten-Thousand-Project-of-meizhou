package com.yunshangdongshi.village.persistence;

import com.yunshangdongshi.village.domain.VillageRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface VillageMapper {
    @Insert("""
            INSERT INTO village(
                village_code, village_name, organization_id, province, city, district, town, status
            ) VALUES (
                #{villageCode}, #{villageName}, #{organizationId}, #{province},
                #{city}, #{district}, #{town}, 'PENDING_REVIEW'
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(VillageRecord village);

    @Select("""
            SELECT id, village_code, village_name, organization_id, province,
                   city, district, town, status
            FROM village
            WHERE (#{organizationId} IS NULL OR organization_id = #{organizationId})
            ORDER BY id
            """)
    List<VillageRecord> selectByOrganization(@Param("organizationId") Long organizationId);

    @Select("""
            SELECT id, village_code, village_name, organization_id, province,
                   city, district, town, status
            FROM village WHERE id = #{id}
            """)
    VillageRecord selectById(@Param("id") long id);

    @Update("""
            UPDATE village SET status = #{status}, updated_at = UTC_TIMESTAMP(3)
            WHERE id = #{id}
            """)
    int updateStatus(@Param("id") long id, @Param("status") String status);

    @Insert("""
            INSERT INTO village_license(village_id, file_id, review_status)
            VALUES (#{villageId}, #{fileId}, 'PENDING')
            """)
    int insertLicense(@Param("villageId") long villageId, @Param("fileId") Long fileId);

    @Update("""
            UPDATE village_license
            SET review_status = #{reviewStatus},
                reviewed_by = #{reviewedBy},
                reviewed_at = UTC_TIMESTAMP(3),
                reject_reason = #{reason}
            WHERE id = (
                SELECT id FROM (
                    SELECT id FROM village_license
                    WHERE village_id = #{villageId}
                    ORDER BY id DESC LIMIT 1
                ) latest
            )
            """)
    int reviewLatestLicense(
            @Param("villageId") long villageId,
            @Param("reviewStatus") String reviewStatus,
            @Param("reviewedBy") long reviewedBy,
            @Param("reason") String reason
    );

    @Select("""
            SELECT COUNT(1) FROM village_license
            WHERE village_id = #{villageId} AND review_status = 'APPROVED'
            """)
    int countApprovedLicense(@Param("villageId") long villageId);
}
