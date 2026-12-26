package com.yunshangdongshi.automobile.persistence;

import com.yunshangdongshi.automobile.domain.AutomobileConsultationRecord;
import com.yunshangdongshi.automobile.domain.AutomobileFollowUpRecord;
import com.yunshangdongshi.automobile.domain.AutomobileLeadRecord;
import com.yunshangdongshi.automobile.domain.AutomobileReminderConfigRecord;
import com.yunshangdongshi.automobile.domain.AutomobileTestDriveRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface AutomobileInquiryMapper {
    @Insert("""
            INSERT INTO automobile_lead(
                lead_no, user_id, contact_name, mobile_encrypted, mobile_hash,
                mobile_last4, created_at, updated_at
            ) VALUES (
                #{leadNo}, #{userId}, #{contactName}, #{mobileEncrypted}, #{mobileHash},
                #{mobileLast4}, #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertLead(AutomobileLeadRecord lead);

    @Select("""
            SELECT id, lead_no, user_id, contact_name, mobile_encrypted, mobile_hash,
                   mobile_last4, assigned_user_id, assigned_by, assigned_at,
                   last_follow_up_at, created_at, updated_at,
                   (SELECT COUNT(*) FROM automobile_consultation c WHERE c.lead_id = l.id) AS consultation_count,
                   (SELECT COUNT(*) FROM automobile_test_drive t WHERE t.lead_id = l.id) AS test_drive_count
            FROM automobile_lead l
            WHERE user_id = #{userId}
            """)
    AutomobileLeadRecord selectLeadByUserId(@Param("userId") long userId);

    @Select("""
            SELECT id, lead_no, user_id, contact_name, mobile_encrypted, mobile_hash,
                   mobile_last4, assigned_user_id, assigned_by, assigned_at,
                   last_follow_up_at, created_at, updated_at,
                   (SELECT COUNT(*) FROM automobile_consultation c WHERE c.lead_id = l.id) AS consultation_count,
                   (SELECT COUNT(*) FROM automobile_test_drive t WHERE t.lead_id = l.id) AS test_drive_count
            FROM automobile_lead l
            WHERE lead_no = #{leadNo}
            """)
    AutomobileLeadRecord selectLeadByNo(@Param("leadNo") String leadNo);

    @Update("""
            UPDATE automobile_lead
            SET contact_name = #{contactName},
                mobile_encrypted = #{mobileEncrypted},
                mobile_hash = #{mobileHash},
                mobile_last4 = #{mobileLast4},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{leadId}
            """)
    int updateLeadContact(
            @Param("leadId") long leadId,
            @Param("contactName") String contactName,
            @Param("mobileEncrypted") byte[] mobileEncrypted,
            @Param("mobileHash") String mobileHash,
            @Param("mobileLast4") String mobileLast4
    );

    @Update("""
            UPDATE automobile_lead
            SET assigned_user_id = #{assignedUserId},
                assigned_by = #{assignedBy},
                assigned_at = #{assignedAt},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{leadId}
            """)
    int assignLead(
            @Param("leadId") long leadId,
            @Param("assignedUserId") long assignedUserId,
            @Param("assignedBy") long assignedBy,
            @Param("assignedAt") LocalDateTime assignedAt
    );

    @Update("""
            UPDATE automobile_lead
            SET last_follow_up_at = #{followedAt},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{leadId}
            """)
    int touchFollowUp(
            @Param("leadId") long leadId,
            @Param("followedAt") LocalDateTime followedAt
    );

    @Select("""
            <script>
            SELECT l.id, l.lead_no, l.user_id, l.contact_name, l.mobile_encrypted,
                   l.mobile_hash, l.mobile_last4, l.assigned_user_id, l.assigned_by,
                   l.assigned_at, l.last_follow_up_at, l.created_at, l.updated_at,
                   (SELECT COUNT(*) FROM automobile_consultation c WHERE c.lead_id = l.id) AS consultation_count,
                   (SELECT COUNT(*) FROM automobile_test_drive t WHERE t.lead_id = l.id) AS test_drive_count
            FROM automobile_lead l
            <where>
                <if test="keyword != null">AND (
                    l.lead_no LIKE CONCAT('%', #{keyword}, '%')
                    OR l.contact_name LIKE CONCAT('%', #{keyword}, '%')
                    OR l.mobile_last4 LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="assignmentStatus == 'UNASSIGNED'">AND l.assigned_user_id IS NULL</if>
                <if test="assignmentStatus == 'ASSIGNED'">AND l.assigned_user_id IS NOT NULL</if>
                <if test="assignedUserId != null">AND l.assigned_user_id = #{assignedUserId}</if>
            </where>
            ORDER BY l.updated_at DESC, l.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileLeadRecord> selectAdmin(
            @Param("keyword") String keyword,
            @Param("assignmentStatus") String assignmentStatus,
            @Param("assignedUserId") Long assignedUserId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_lead l
            <where>
                <if test="keyword != null">AND (
                    l.lead_no LIKE CONCAT('%', #{keyword}, '%')
                    OR l.contact_name LIKE CONCAT('%', #{keyword}, '%')
                    OR l.mobile_last4 LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="assignmentStatus == 'UNASSIGNED'">AND l.assigned_user_id IS NULL</if>
                <if test="assignmentStatus == 'ASSIGNED'">AND l.assigned_user_id IS NOT NULL</if>
                <if test="assignedUserId != null">AND l.assigned_user_id = #{assignedUserId}</if>
            </where>
            </script>
            """)
    long countAdmin(
            @Param("keyword") String keyword,
            @Param("assignmentStatus") String assignmentStatus,
            @Param("assignedUserId") Long assignedUserId
    );

    @Insert("""
            INSERT INTO automobile_consultation(
                consultation_no, lead_id, user_id, model_id, model_name_snapshot,
                brand_name_snapshot, contact_name, mobile_encrypted, mobile_hash,
                mobile_last4, content, created_at
            ) VALUES (
                #{consultationNo}, #{leadId}, #{userId}, #{modelId}, #{modelNameSnapshot},
                #{brandNameSnapshot}, #{contactName}, #{mobileEncrypted}, #{mobileHash},
                #{mobileLast4}, #{content}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertConsultation(AutomobileConsultationRecord consultation);

    @Select("""
            SELECT c.id, c.consultation_no, c.lead_id, c.user_id, c.model_id,
                   c.model_name_snapshot, c.brand_name_snapshot, c.contact_name,
                   c.mobile_encrypted, c.mobile_hash, c.mobile_last4, c.content,
                   c.created_at, l.lead_no
            FROM automobile_consultation c
            JOIN automobile_lead l ON l.id = c.lead_id
            WHERE c.lead_id = #{leadId}
            ORDER BY c.created_at DESC, c.id DESC
            """)
    List<AutomobileConsultationRecord> listConsultationsByLead(
            @Param("leadId") long leadId
    );

    @Select("""
            <script>
            SELECT c.id, c.consultation_no, c.lead_id, c.user_id, c.model_id,
                   c.model_name_snapshot, c.brand_name_snapshot, c.contact_name,
                   c.mobile_encrypted, c.mobile_hash, c.mobile_last4, c.content,
                   c.created_at, l.lead_no
            FROM automobile_consultation c
            JOIN automobile_lead l ON l.id = c.lead_id
            <where>
                <if test="keyword != null">AND (
                    c.consultation_no LIKE CONCAT('%', #{keyword}, '%')
                    OR l.lead_no LIKE CONCAT('%', #{keyword}, '%')
                    OR c.contact_name LIKE CONCAT('%', #{keyword}, '%')
                    OR c.model_name_snapshot LIKE CONCAT('%', #{keyword}, '%')
                    OR c.mobile_last4 LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="modelId != null">AND c.model_id = #{modelId}</if>
            </where>
            ORDER BY c.created_at DESC, c.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileConsultationRecord> selectConsultationsAdmin(
            @Param("keyword") String keyword,
            @Param("modelId") Long modelId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_consultation c
            JOIN automobile_lead l ON l.id = c.lead_id
            <where>
                <if test="keyword != null">AND (
                    c.consultation_no LIKE CONCAT('%', #{keyword}, '%')
                    OR l.lead_no LIKE CONCAT('%', #{keyword}, '%')
                    OR c.contact_name LIKE CONCAT('%', #{keyword}, '%')
                    OR c.model_name_snapshot LIKE CONCAT('%', #{keyword}, '%')
                    OR c.mobile_last4 LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="modelId != null">AND c.model_id = #{modelId}</if>
            </where>
            </script>
            """)
    long countConsultationsAdmin(
            @Param("keyword") String keyword,
            @Param("modelId") Long modelId
    );

    @Insert("""
            INSERT INTO automobile_test_drive(
                test_drive_no, lead_id, user_id, model_id, model_name_snapshot,
                brand_name_snapshot, contact_name, mobile_encrypted, mobile_hash,
                mobile_last4, preferred_time_slot, note, status, created_at
            ) VALUES (
                #{testDriveNo}, #{leadId}, #{userId}, #{modelId}, #{modelNameSnapshot},
                #{brandNameSnapshot}, #{contactName}, #{mobileEncrypted}, #{mobileHash},
                #{mobileLast4}, #{preferredTimeSlot}, #{note}, 'REQUESTED', #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertTestDrive(AutomobileTestDriveRecord testDrive);

    @Select("""
            SELECT t.id, t.test_drive_no, t.lead_id, t.user_id, t.model_id,
                   t.model_name_snapshot, t.brand_name_snapshot, t.contact_name,
                   t.mobile_encrypted, t.mobile_hash, t.mobile_last4,
                   t.preferred_time_slot, t.note, t.status, t.created_at, l.lead_no
            FROM automobile_test_drive t
            JOIN automobile_lead l ON l.id = t.lead_id
            WHERE t.lead_id = #{leadId}
            ORDER BY t.created_at DESC, t.id DESC
            """)
    List<AutomobileTestDriveRecord> listTestDrivesByLead(
            @Param("leadId") long leadId
    );

    @Select("""
            <script>
            SELECT t.id, t.test_drive_no, t.lead_id, t.user_id, t.model_id,
                   t.model_name_snapshot, t.brand_name_snapshot, t.contact_name,
                   t.mobile_encrypted, t.mobile_hash, t.mobile_last4,
                   t.preferred_time_slot, t.note, t.status, t.created_at, l.lead_no
            FROM automobile_test_drive t
            JOIN automobile_lead l ON l.id = t.lead_id
            <where>
                <if test="keyword != null">AND (
                    t.test_drive_no LIKE CONCAT('%', #{keyword}, '%')
                    OR l.lead_no LIKE CONCAT('%', #{keyword}, '%')
                    OR t.contact_name LIKE CONCAT('%', #{keyword}, '%')
                    OR t.model_name_snapshot LIKE CONCAT('%', #{keyword}, '%')
                    OR t.mobile_last4 LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="modelId != null">AND t.model_id = #{modelId}</if>
            </where>
            ORDER BY t.created_at DESC, t.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileTestDriveRecord> selectTestDrivesAdmin(
            @Param("keyword") String keyword,
            @Param("modelId") Long modelId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_test_drive t
            JOIN automobile_lead l ON l.id = t.lead_id
            <where>
                <if test="keyword != null">AND (
                    t.test_drive_no LIKE CONCAT('%', #{keyword}, '%')
                    OR l.lead_no LIKE CONCAT('%', #{keyword}, '%')
                    OR t.contact_name LIKE CONCAT('%', #{keyword}, '%')
                    OR t.model_name_snapshot LIKE CONCAT('%', #{keyword}, '%')
                    OR t.mobile_last4 LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="modelId != null">AND t.model_id = #{modelId}</if>
            </where>
            </script>
            """)
    long countTestDrivesAdmin(
            @Param("keyword") String keyword,
            @Param("modelId") Long modelId
    );

    @Insert("""
            INSERT INTO automobile_lead_follow_up(
                follow_up_no, lead_id, operator_user_id, content, next_follow_up_at
            ) VALUES (
                #{followUpNo}, #{leadId}, #{operatorUserId}, #{content}, #{nextFollowUpAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertFollowUp(AutomobileFollowUpRecord followUp);

    @Select("""
            SELECT id, follow_up_no, lead_id, operator_user_id, content,
                   next_follow_up_at, created_at
            FROM automobile_lead_follow_up
            WHERE lead_id = #{leadId}
            ORDER BY created_at DESC, id DESC
            """)
    List<AutomobileFollowUpRecord> listFollowUps(@Param("leadId") long leadId);

    @Select("""
            SELECT id, config_code, enabled, unfollowed_hours, updated_by, updated_at
            FROM automobile_reminder_config
            WHERE config_code = #{configCode}
            """)
    AutomobileReminderConfigRecord selectReminderConfig(
            @Param("configCode") String configCode
    );

    @Update("""
            UPDATE automobile_reminder_config
            SET enabled = #{enabled},
                unfollowed_hours = #{unfollowedHours},
                updated_by = #{updatedBy},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE config_code = #{configCode}
            """)
    int updateReminderConfig(
            @Param("configCode") String configCode,
            @Param("enabled") boolean enabled,
            @Param("unfollowedHours") Integer unfollowedHours,
            @Param("updatedBy") long updatedBy
    );
}
