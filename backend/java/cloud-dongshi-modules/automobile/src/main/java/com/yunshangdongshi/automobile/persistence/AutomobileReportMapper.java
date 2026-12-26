package com.yunshangdongshi.automobile.persistence;

import com.yunshangdongshi.automobile.domain.AutomobileCampaignRegistrationRecord;
import com.yunshangdongshi.automobile.domain.AutomobileConsultationRecord;
import com.yunshangdongshi.automobile.domain.AutomobileExportTaskRecord;
import com.yunshangdongshi.automobile.domain.AutomobileLeadRecord;
import com.yunshangdongshi.automobile.domain.AutomobileMetricCountRecord;
import com.yunshangdongshi.automobile.domain.AutomobileTestDriveRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

public interface AutomobileReportMapper {
    @Insert("""
            INSERT INTO automobile_model_view(model_id, model_no_snapshot, viewed_at)
            VALUES (#{modelId}, #{modelNo}, #{viewedAt})
            """)
    int insertModelView(
            @Param("modelId") long modelId,
            @Param("modelNo") String modelNo,
            @Param("viewedAt") LocalDateTime viewedAt
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_model_view
            WHERE viewed_at &gt;= #{fromInclusive}
              AND viewed_at &lt; #{toExclusive}
              <if test="modelId != null">AND model_id = #{modelId}</if>
            </script>
            """)
    long countViews(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_consultation
            WHERE created_at &gt;= #{fromInclusive}
              AND created_at &lt; #{toExclusive}
              <if test="modelId != null">AND model_id = #{modelId}</if>
            </script>
            """)
    long countConsultations(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_test_drive
            WHERE created_at &gt;= #{fromInclusive}
              AND created_at &lt; #{toExclusive}
              <if test="modelId != null">AND model_id = #{modelId}</if>
            </script>
            """)
    long countTestDrives(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT v.model_id, m.model_no, m.model_name, COUNT(*) AS metric_count
            FROM automobile_model_view v
            JOIN automobile_model m ON m.id = v.model_id
            WHERE v.viewed_at &gt;= #{fromInclusive}
              AND v.viewed_at &lt; #{toExclusive}
              <if test="modelId != null">AND v.model_id = #{modelId}</if>
            GROUP BY v.model_id, m.model_no, m.model_name
            </script>
            """)
    List<AutomobileMetricCountRecord> selectViewCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT c.model_id, m.model_no, m.model_name, COUNT(*) AS metric_count
            FROM automobile_consultation c
            JOIN automobile_model m ON m.id = c.model_id
            WHERE c.created_at &gt;= #{fromInclusive}
              AND c.created_at &lt; #{toExclusive}
              AND c.model_id IS NOT NULL
              <if test="modelId != null">AND c.model_id = #{modelId}</if>
            GROUP BY c.model_id, m.model_no, m.model_name
            </script>
            """)
    List<AutomobileMetricCountRecord> selectConsultationCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT t.model_id, m.model_no, m.model_name, COUNT(*) AS metric_count
            FROM automobile_test_drive t
            JOIN automobile_model m ON m.id = t.model_id
            WHERE t.created_at &gt;= #{fromInclusive}
              AND t.created_at &lt; #{toExclusive}
              <if test="modelId != null">AND t.model_id = #{modelId}</if>
            GROUP BY t.model_id, m.model_no, m.model_name
            </script>
            """)
    List<AutomobileMetricCountRecord> selectTestDriveCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT l.id, l.lead_no, l.user_id, l.contact_name, l.mobile_encrypted,
                   l.mobile_hash, l.mobile_last4, l.assigned_user_id, l.assigned_by,
                   l.assigned_at, l.last_follow_up_at, l.created_at, l.updated_at,
                   (SELECT COUNT(*) FROM automobile_consultation c WHERE c.lead_id = l.id) AS consultation_count,
                   (SELECT COUNT(*) FROM automobile_test_drive t WHERE t.lead_id = l.id) AS test_drive_count
            FROM automobile_lead l
            WHERE l.created_at &gt;= #{fromInclusive}
              AND l.created_at &lt; #{toExclusive}
            ORDER BY l.created_at DESC, l.id DESC
            </script>
            """)
    List<AutomobileLeadRecord> selectLeadsForReport(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            <script>
            SELECT c.id, c.consultation_no, c.lead_id, c.user_id, c.model_id,
                   c.model_name_snapshot, c.brand_name_snapshot, c.contact_name,
                   c.mobile_encrypted, c.mobile_hash, c.mobile_last4, c.content,
                   c.created_at, l.lead_no
            FROM automobile_consultation c
            JOIN automobile_lead l ON l.id = c.lead_id
            WHERE c.created_at &gt;= #{fromInclusive}
              AND c.created_at &lt; #{toExclusive}
              <if test="modelId != null">AND c.model_id = #{modelId}</if>
            ORDER BY c.created_at DESC, c.id DESC
            </script>
            """)
    List<AutomobileConsultationRecord> selectConsultationsForReport(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT t.id, t.test_drive_no, t.lead_id, t.user_id, t.model_id,
                   t.model_name_snapshot, t.brand_name_snapshot, t.contact_name,
                   t.mobile_encrypted, t.mobile_hash, t.mobile_last4,
                   t.preferred_time_slot, t.note, t.status, t.created_at, l.lead_no
            FROM automobile_test_drive t
            JOIN automobile_lead l ON l.id = t.lead_id
            WHERE t.created_at &gt;= #{fromInclusive}
              AND t.created_at &lt; #{toExclusive}
              <if test="modelId != null">AND t.model_id = #{modelId}</if>
            ORDER BY t.created_at DESC, t.id DESC
            </script>
            """)
    List<AutomobileTestDriveRecord> selectTestDrivesForReport(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            SELECT r.id, r.registration_no, r.campaign_id, c.campaign_no,
                   r.campaign_version_id, r.campaign_version_no, r.user_id,
                   r.model_id, r.campaign_title_snapshot, r.model_name_snapshot,
                   r.contact_name, r.mobile_encrypted, r.mobile_hash,
                   r.mobile_last4, r.rule_snapshot_json, r.registration_data_json,
                   r.status, r.created_at
            FROM automobile_campaign_registration r
            JOIN automobile_campaign c ON c.id = r.campaign_id
            WHERE r.created_at &gt;= #{fromInclusive}
              AND r.created_at &lt; #{toExclusive}
              <if test="modelId != null">AND r.model_id = #{modelId}</if>
            ORDER BY r.created_at DESC, r.id DESC
            </script>
            """)
    List<AutomobileCampaignRegistrationRecord> selectRegistrationsForReport(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("modelId") Long modelId
    );

    @Insert("""
            INSERT INTO automobile_export_task(
                export_no, report_type, operator_user_id, from_inclusive,
                to_exclusive, model_id, metric_version, query_summary,
                row_count, file_name, content_type, file_size, file_sha256
            ) VALUES (
                #{exportNo}, #{reportType}, #{operatorUserId}, #{fromInclusive},
                #{toExclusive}, #{modelId}, #{metricVersion}, #{querySummary},
                #{rowCount}, #{fileName}, #{contentType}, #{fileSize}, #{fileSha256}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertExportTask(AutomobileExportTaskRecord task);
}
