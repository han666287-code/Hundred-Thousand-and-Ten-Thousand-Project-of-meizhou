package com.yunshangdongshi.tourism.persistence;

import com.yunshangdongshi.tourism.domain.TourismContentRecord;
import com.yunshangdongshi.tourism.domain.TourismContentRevisionRecord;
import com.yunshangdongshi.tourism.domain.TourismReviewRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface TourismContentMapper {
    String ADMIN_BASE_SELECT = """
            SELECT c.id, c.content_no, c.scope_type, c.village_id,
                   v.village_name, v.organization_id, v.status AS village_status,
                   c.category_id, cat.category_code, cat.category_name,
                   c.status, c.current_revision_id, c.published_revision_id,
                   r.revision_no AS current_revision_no,
                   r.title AS current_title,
                   r.summary AS current_summary,
                   r.cover_file_no AS current_cover_file_no,
                   r.source_name AS current_source_name,
                   r.valid_from AS current_valid_from,
                   r.valid_until AS current_valid_until,
                   r.published_at AS current_published_at,
                   r.review_status AS current_review_status,
                   c.created_by, c.published_at, c.off_shelf_at,
                   c.off_shelf_by_user_id, c.off_shelf_source,
                   c.created_at, c.updated_at
            FROM tourism_content c
            JOIN tourism_category cat ON cat.id = c.category_id
            LEFT JOIN village v ON v.id = c.village_id
            LEFT JOIN tourism_content_revision r ON r.id = c.current_revision_id
            """;

    @Insert("""
            INSERT INTO tourism_content(
                content_no, scope_type, village_id, category_id, status,
                created_by, created_at, updated_at
            ) VALUES (
                #{contentNo}, #{scopeType}, #{villageId}, #{categoryId}, 'DRAFT',
                #{createdBy}, #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertContent(TourismContentRecord content);

    @Insert("""
            INSERT INTO tourism_content_revision(
                content_id, revision_no, title, summary, body_text, cover_file_no,
                source_name, source_reference, source_published_at,
                valid_from, valid_until, review_status, created_by, created_at
            ) VALUES (
                #{contentId}, #{revisionNo}, #{title}, #{summary}, #{bodyText},
                #{coverFileNo}, #{sourceName}, #{sourceReference},
                #{sourcePublishedAt}, #{validFrom}, #{validUntil}, 'DRAFT',
                #{createdBy}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRevision(TourismContentRevisionRecord revision);

    @Update("""
            UPDATE tourism_content
            SET current_revision_id = #{revisionId},
                updated_at = #{updatedAt}
            WHERE id = #{contentId}
            """)
    int updateCurrentRevision(
            @Param("contentId") long contentId,
            @Param("revisionId") long revisionId,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    @Select(ADMIN_BASE_SELECT + " WHERE c.id = #{id}")
    TourismContentRecord selectById(@Param("id") long id);

    @Select(ADMIN_BASE_SELECT + " WHERE c.content_no = #{contentNo}")
    TourismContentRecord selectByNo(@Param("contentNo") String contentNo);

    @Select(ADMIN_BASE_SELECT + " WHERE c.content_no = #{contentNo} FOR UPDATE")
    TourismContentRecord selectByNoForUpdate(@Param("contentNo") String contentNo);

    @Select("""
            <script>
            """ + ADMIN_BASE_SELECT + """
            <where>
                <if test="keyword != null">AND (
                    c.content_no LIKE CONCAT('%', #{keyword}, '%')
                    OR r.title LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="scopeType != null">AND c.scope_type = #{scopeType}</if>
                <if test="status != null">AND c.status = #{status}</if>
                <if test="categoryCode != null">AND cat.category_code = #{categoryCode}</if>
                <if test="villageId != null">AND c.village_id = #{villageId}</if>
                <if test="restrictVillages">
                    AND (
                        c.scope_type = 'PUBLIC'
                        OR c.village_id IN
                        <foreach collection="villageIds" item="allowedId" open="(" separator="," close=")">
                            #{allowedId}
                        </foreach>
                    )
                </if>
            </where>
            ORDER BY c.updated_at DESC, c.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<TourismContentRecord> selectAdmin(
            @Param("keyword") String keyword,
            @Param("scopeType") String scopeType,
            @Param("status") String status,
            @Param("categoryCode") String categoryCode,
            @Param("villageId") Long villageId,
            @Param("restrictVillages") boolean restrictVillages,
            @Param("villageIds") List<Long> villageIds,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM tourism_content c
            JOIN tourism_category cat ON cat.id = c.category_id
            LEFT JOIN tourism_content_revision r ON r.id = c.current_revision_id
            <where>
                <if test="keyword != null">AND (
                    c.content_no LIKE CONCAT('%', #{keyword}, '%')
                    OR r.title LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="scopeType != null">AND c.scope_type = #{scopeType}</if>
                <if test="status != null">AND c.status = #{status}</if>
                <if test="categoryCode != null">AND cat.category_code = #{categoryCode}</if>
                <if test="villageId != null">AND c.village_id = #{villageId}</if>
                <if test="restrictVillages">
                    AND (
                        c.scope_type = 'PUBLIC'
                        OR c.village_id IN
                        <foreach collection="villageIds" item="allowedId" open="(" separator="," close=")">
                            #{allowedId}
                        </foreach>
                    )
                </if>
            </where>
            </script>
            """)
    long countAdmin(
            @Param("keyword") String keyword,
            @Param("scopeType") String scopeType,
            @Param("status") String status,
            @Param("categoryCode") String categoryCode,
            @Param("villageId") Long villageId,
            @Param("restrictVillages") boolean restrictVillages,
            @Param("villageIds") List<Long> villageIds
    );

    @Select("""
            <script>
            SELECT c.id, c.content_no, c.scope_type, c.village_id,
                   v.village_name, v.status AS village_status,
                   c.category_id, cat.category_code, cat.category_name,
                   c.status, c.current_revision_id, c.published_revision_id,
                   r.revision_no AS current_revision_no,
                   r.title AS current_title,
                   r.summary AS current_summary,
                   r.cover_file_no AS current_cover_file_no,
                   r.source_name AS current_source_name,
                   r.valid_from AS current_valid_from,
                   r.valid_until AS current_valid_until,
                   r.published_at AS current_published_at,
                   r.review_status AS current_review_status,
                   c.created_by, c.published_at, c.off_shelf_at,
                   c.off_shelf_by_user_id, c.off_shelf_source,
                   c.created_at, c.updated_at
            FROM tourism_content c
            JOIN tourism_content_revision r ON r.id = c.published_revision_id
            JOIN tourism_category cat ON cat.id = c.category_id
            LEFT JOIN village v ON v.id = c.village_id
            WHERE c.status = 'PUBLISHED'
              AND r.review_status = 'PUBLISHED'
              AND (r.valid_from IS NULL OR r.valid_from &lt;= #{now})
              AND (r.valid_until IS NULL OR r.valid_until &gt; #{now})
              AND (c.scope_type = 'PUBLIC' OR v.status = 'ENABLED')
              <if test="keyword != null">AND (
                  c.content_no LIKE CONCAT('%', #{keyword}, '%')
                  OR r.title LIKE CONCAT('%', #{keyword}, '%')
                  OR r.summary LIKE CONCAT('%', #{keyword}, '%')
              )</if>
              <if test="categoryCode != null">AND cat.category_code = #{categoryCode}</if>
              <if test="villageId != null">AND c.village_id = #{villageId}</if>
            ORDER BY c.published_at DESC, c.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<TourismContentRecord> selectPublic(
            @Param("keyword") String keyword,
            @Param("categoryCode") String categoryCode,
            @Param("villageId") Long villageId,
            @Param("now") LocalDateTime now,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM tourism_content c
            JOIN tourism_content_revision r ON r.id = c.published_revision_id
            JOIN tourism_category cat ON cat.id = c.category_id
            LEFT JOIN village v ON v.id = c.village_id
            WHERE c.status = 'PUBLISHED'
              AND r.review_status = 'PUBLISHED'
              AND (r.valid_from IS NULL OR r.valid_from &lt;= #{now})
              AND (r.valid_until IS NULL OR r.valid_until &gt; #{now})
              AND (c.scope_type = 'PUBLIC' OR v.status = 'ENABLED')
              <if test="keyword != null">AND (
                  c.content_no LIKE CONCAT('%', #{keyword}, '%')
                  OR r.title LIKE CONCAT('%', #{keyword}, '%')
                  OR r.summary LIKE CONCAT('%', #{keyword}, '%')
              )</if>
              <if test="categoryCode != null">AND cat.category_code = #{categoryCode}</if>
              <if test="villageId != null">AND c.village_id = #{villageId}</if>
            </script>
            """)
    long countPublic(
            @Param("keyword") String keyword,
            @Param("categoryCode") String categoryCode,
            @Param("villageId") Long villageId,
            @Param("now") LocalDateTime now
    );

    @Select("""
            <script>
            SELECT c.id, c.content_no, c.scope_type, c.village_id,
                   v.village_name, v.status AS village_status,
                   c.category_id, cat.category_code, cat.category_name,
                   c.status, c.current_revision_id, c.published_revision_id,
                   r.revision_no AS current_revision_no,
                   r.title AS current_title,
                   r.summary AS current_summary,
                   r.cover_file_no AS current_cover_file_no,
                   r.source_name AS current_source_name,
                   r.valid_from AS current_valid_from,
                   r.valid_until AS current_valid_until,
                   r.published_at AS current_published_at,
                   r.review_status AS current_review_status,
                   c.created_by, c.published_at, c.off_shelf_at,
                   c.off_shelf_by_user_id, c.off_shelf_source,
                   c.created_at, c.updated_at
            FROM tourism_content c
            JOIN tourism_content_revision r ON r.id = c.published_revision_id
            JOIN tourism_category cat ON cat.id = c.category_id
            LEFT JOIN village v ON v.id = c.village_id
            WHERE c.content_no = #{contentNo}
              AND c.status = 'PUBLISHED'
              AND r.review_status = 'PUBLISHED'
              AND (r.valid_from IS NULL OR r.valid_from &lt;= #{now})
              AND (r.valid_until IS NULL OR r.valid_until &gt; #{now})
              AND (c.scope_type = 'PUBLIC' OR v.status = 'ENABLED')
            </script>
            """)
    TourismContentRecord selectPublicByNo(
            @Param("contentNo") String contentNo,
            @Param("now") LocalDateTime now
    );

    @Select("""
            SELECT id, content_id, revision_no, title, summary, body_text,
                   cover_file_no, source_name, source_reference,
                   source_published_at, valid_from, valid_until,
                   review_status, reviewed_by, reviewed_at, review_reason,
                   created_by, created_at, published_at
            FROM tourism_content_revision
            WHERE id = #{id}
            """)
    TourismContentRevisionRecord selectRevision(@Param("id") long id);

    @Select("""
            SELECT id, content_id, revision_no, title, summary, body_text,
                   cover_file_no, source_name, source_reference,
                   source_published_at, valid_from, valid_until,
                   review_status, reviewed_by, reviewed_at, review_reason,
                   created_by, created_at, published_at
            FROM tourism_content_revision
            WHERE content_id = #{contentId}
            ORDER BY revision_no DESC
            """)
    List<TourismContentRevisionRecord> listRevisions(
            @Param("contentId") long contentId
    );

    @Update("""
            UPDATE tourism_content_revision
            SET review_status = 'PENDING_REVIEW'
            WHERE id = #{revisionId}
              AND review_status IN ('DRAFT', 'REJECTED')
            """)
    int markPendingReview(@Param("revisionId") long revisionId);

    @Update("""
            UPDATE tourism_content_revision
            SET review_status = #{decision},
                reviewed_by = #{reviewedBy},
                reviewed_at = #{reviewedAt},
                review_reason = #{reason}
            WHERE id = #{revisionId}
              AND review_status = 'PENDING_REVIEW'
            """)
    int reviewRevision(
            @Param("revisionId") long revisionId,
            @Param("decision") String decision,
            @Param("reviewedBy") long reviewedBy,
            @Param("reviewedAt") LocalDateTime reviewedAt,
            @Param("reason") String reason
    );

    @Update("""
            UPDATE tourism_content_revision
            SET review_status = 'SUPERSEDED'
            WHERE id = #{revisionId}
              AND review_status = 'PUBLISHED'
            """)
    int markSuperseded(@Param("revisionId") long revisionId);

    @Update("""
            UPDATE tourism_content_revision
            SET review_status = 'PUBLISHED',
                published_at = #{publishedAt}
            WHERE id = #{revisionId}
              AND review_status IN ('DRAFT', 'APPROVED')
            """)
    int markRevisionPublished(
            @Param("revisionId") long revisionId,
            @Param("publishedAt") LocalDateTime publishedAt
    );

    @Update("""
            UPDATE tourism_content
            SET status = 'PUBLISHED',
                published_revision_id = #{revisionId},
                published_at = #{publishedAt},
                off_shelf_at = NULL,
                off_shelf_by_user_id = NULL,
                off_shelf_source = NULL,
                updated_at = #{publishedAt}
            WHERE id = #{contentId}
              AND status IN ('DRAFT', 'PUBLISHED', 'OFF_SHELF')
            """)
    int markContentPublished(
            @Param("contentId") long contentId,
            @Param("revisionId") long revisionId,
            @Param("publishedAt") LocalDateTime publishedAt
    );

    @Update("""
            UPDATE tourism_content
            SET status = 'OFF_SHELF',
                off_shelf_at = #{offShelfAt},
                off_shelf_by_user_id = #{operatorUserId},
                off_shelf_source = #{source},
                updated_at = #{offShelfAt}
            WHERE id = #{contentId}
              AND status = 'PUBLISHED'
            """)
    int markContentOffShelf(
            @Param("contentId") long contentId,
            @Param("offShelfAt") LocalDateTime offShelfAt,
            @Param("operatorUserId") long operatorUserId,
            @Param("source") String source
    );

    @Insert("""
            INSERT INTO tourism_review(
                review_no, content_id, revision_id, action_code,
                operator_user_id, reason, created_at
            ) VALUES (
                #{reviewNo}, #{contentId}, #{revisionId}, #{actionCode},
                #{operatorUserId}, #{reason}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertReview(TourismReviewRecord review);

    @Select("""
            SELECT id, review_no, content_id, revision_id, action_code,
                   operator_user_id, reason, created_at
            FROM tourism_review
            WHERE content_id = #{contentId}
            ORDER BY created_at DESC, id DESC
            """)
    List<TourismReviewRecord> listReviews(@Param("contentId") long contentId);
}
