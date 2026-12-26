package com.yunshangdongshi.automobile.persistence;

import com.yunshangdongshi.automobile.domain.AutomobileCampaignRecord;
import com.yunshangdongshi.automobile.domain.AutomobileCampaignRegistrationRecord;
import com.yunshangdongshi.automobile.domain.AutomobileCampaignVersionRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface AutomobileCampaignMapper {
    String CAMP_BASE_SELECT = """
            SELECT c.id, c.campaign_no, c.title, c.summary, c.model_id,
                   m.model_name, c.status, c.current_version_id,
                   v.version_no AS current_version_no, v.rule_json,
                   v.registration_enabled, c.created_by, c.published_at,
                   c.off_shelf_at, c.created_at, c.updated_at
            FROM automobile_campaign c
            LEFT JOIN automobile_model m ON m.id = c.model_id
            JOIN automobile_campaign_version v ON v.id = c.current_version_id
            """;

    @Insert("""
            INSERT INTO automobile_campaign(
                campaign_no, title, summary, model_id, status, created_by,
                created_at, updated_at
            ) VALUES (
                #{campaignNo}, #{title}, #{summary}, #{modelId}, 'DRAFT', #{createdBy},
                #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertCampaign(AutomobileCampaignRecord campaign);

    @Insert("""
            INSERT INTO automobile_campaign_version(
                campaign_id, version_no, rule_json, registration_enabled,
                created_by, created_at
            ) VALUES (
                #{campaignId}, #{versionNo}, #{ruleJson}, #{registrationEnabled},
                #{createdBy}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertVersion(AutomobileCampaignVersionRecord version);

    @Update("""
            UPDATE automobile_campaign
            SET current_version_id = #{versionId},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{campaignId}
            """)
    int setCurrentVersion(
            @Param("campaignId") long campaignId,
            @Param("versionId") long versionId
    );

    @Select(CAMP_BASE_SELECT + " WHERE c.campaign_no = #{campaignNo}")
    AutomobileCampaignRecord selectByNo(@Param("campaignNo") String campaignNo);

    @Select("""
            <script>
            """ + CAMP_BASE_SELECT + """
            <where>
                c.status = 'PUBLISHED'
                <if test="keyword != null">AND (
                    c.campaign_no LIKE CONCAT('%', #{keyword}, '%')
                    OR c.title LIKE CONCAT('%', #{keyword}, '%')
                    OR c.summary LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="modelId != null">AND c.model_id = #{modelId}</if>
            </where>
            ORDER BY c.published_at DESC, c.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileCampaignRecord> selectPublic(
            @Param("keyword") String keyword,
            @Param("modelId") Long modelId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_campaign c
            WHERE c.status = 'PUBLISHED'
            <if test="keyword != null">AND (
                c.campaign_no LIKE CONCAT('%', #{keyword}, '%')
                OR c.title LIKE CONCAT('%', #{keyword}, '%')
                OR c.summary LIKE CONCAT('%', #{keyword}, '%')
            )</if>
            <if test="modelId != null">AND c.model_id = #{modelId}</if>
            </script>
            """)
    long countPublic(
            @Param("keyword") String keyword,
            @Param("modelId") Long modelId
    );

    @Select("""
            <script>
            """ + CAMP_BASE_SELECT + """
            <where>
                <if test="keyword != null">AND (
                    c.campaign_no LIKE CONCAT('%', #{keyword}, '%')
                    OR c.title LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="status != null">AND c.status = #{status}</if>
                <if test="modelId != null">AND c.model_id = #{modelId}</if>
            </where>
            ORDER BY c.updated_at DESC, c.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileCampaignRecord> selectAdmin(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("modelId") Long modelId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_campaign c
            <where>
                <if test="keyword != null">AND (
                    c.campaign_no LIKE CONCAT('%', #{keyword}, '%')
                    OR c.title LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="status != null">AND c.status = #{status}</if>
                <if test="modelId != null">AND c.model_id = #{modelId}</if>
            </where>
            </script>
            """)
    long countAdmin(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("modelId") Long modelId
    );

    @Update("""
            UPDATE automobile_campaign
            SET title = #{title},
                summary = #{summary},
                model_id = #{modelId},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{campaignId} AND status = 'DRAFT'
            """)
    int updateDraft(
            @Param("campaignId") long campaignId,
            @Param("title") String title,
            @Param("summary") String summary,
            @Param("modelId") Long modelId
    );

    @Update("""
            UPDATE automobile_campaign
            SET status = 'PUBLISHED',
                published_at = COALESCE(published_at, #{now}),
                off_shelf_at = NULL,
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{campaignId}
            """)
    int markPublished(
            @Param("campaignId") long campaignId,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE automobile_campaign
            SET status = 'OFF_SHELF',
                off_shelf_at = #{now},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{campaignId} AND status = 'PUBLISHED'
            """)
    int markOffShelf(
            @Param("campaignId") long campaignId,
            @Param("now") LocalDateTime now
    );

    @Insert("""
            INSERT INTO automobile_campaign_registration(
                registration_no, campaign_id, campaign_version_id,
                campaign_version_no, user_id, model_id,
                campaign_title_snapshot, model_name_snapshot, contact_name,
                mobile_encrypted, mobile_hash, mobile_last4,
                rule_snapshot_json, registration_data_json, status, created_at
            ) VALUES (
                #{registrationNo}, #{campaignId}, #{campaignVersionId},
                #{campaignVersionNo}, #{userId}, #{modelId},
                #{campaignTitleSnapshot}, #{modelNameSnapshot}, #{contactName},
                #{mobileEncrypted}, #{mobileHash}, #{mobileLast4},
                #{ruleSnapshotJson}, #{registrationDataJson}, #{status}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRegistration(AutomobileCampaignRegistrationRecord registration);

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
            WHERE r.campaign_id = #{campaignId}
            ORDER BY r.created_at DESC, r.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileCampaignRegistrationRecord> selectRegistrations(
            @Param("campaignId") long campaignId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            SELECT COUNT(*)
            FROM automobile_campaign_registration
            WHERE campaign_id = #{campaignId}
            """)
    long countRegistrations(@Param("campaignId") long campaignId);
}
