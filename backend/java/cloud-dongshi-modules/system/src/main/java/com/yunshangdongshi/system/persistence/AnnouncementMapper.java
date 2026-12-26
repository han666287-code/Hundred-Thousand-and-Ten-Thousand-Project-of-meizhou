package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.AnnouncementRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface AnnouncementMapper {
    String BASE_SELECT = """
            SELECT a.id, a.announcement_no, a.title, a.summary, a.content,
                   a.publisher_type, a.publisher_name, a.target_scope,
                   a.target_village_id, v.village_name AS target_village_name,
                   a.status, a.created_by, a.updated_by, a.published_at,
                   a.off_shelf_at, a.off_shelf_by_user_id, a.off_shelf_reason,
                   a.created_at, a.updated_at
            FROM announcement a
            LEFT JOIN village v ON v.id = a.target_village_id
            """;

    @Insert("""
            INSERT INTO announcement(
                announcement_no, title, summary, content, publisher_type,
                publisher_name, target_scope, target_village_id, status,
                created_by, updated_by, created_at, updated_at
            ) VALUES (
                #{announcementNo}, #{title}, #{summary}, #{content}, #{publisherType},
                #{publisherName}, #{targetScope}, #{targetVillageId}, 'DRAFT',
                #{createdBy}, #{updatedBy}, #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AnnouncementRecord announcement);

    @Select(BASE_SELECT + " WHERE a.announcement_no = #{announcementNo}")
    AnnouncementRecord selectByNo(@Param("announcementNo") String announcementNo);

    @Select(BASE_SELECT + " WHERE a.id = #{id}")
    AnnouncementRecord selectById(@Param("id") long id);

    @Select(BASE_SELECT + " WHERE a.announcement_no = #{announcementNo} FOR UPDATE")
    AnnouncementRecord selectByNoForUpdate(
            @Param("announcementNo") String announcementNo
    );

    @Update("""
            UPDATE announcement
            SET title = #{title},
                summary = #{summary},
                content = #{content},
                publisher_name = #{publisherName},
                target_scope = #{targetScope},
                target_village_id = #{targetVillageId},
                updated_by = #{updatedBy},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND status = 'DRAFT'
            """)
    int updateDraft(
            @Param("id") long id,
            @Param("title") String title,
            @Param("summary") String summary,
            @Param("content") String content,
            @Param("publisherName") String publisherName,
            @Param("targetScope") String targetScope,
            @Param("targetVillageId") Long targetVillageId,
            @Param("updatedBy") long updatedBy
    );

    @Update("""
            UPDATE announcement
            SET status = 'PUBLISHED',
                published_at = #{now},
                updated_by = #{operatorUserId},
                updated_at = #{now}
            WHERE id = #{id} AND status = 'DRAFT'
            """)
    int publish(
            @Param("id") long id,
            @Param("operatorUserId") long operatorUserId,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE announcement
            SET status = 'OFF_SHELF',
                off_shelf_at = #{now},
                off_shelf_by_user_id = #{operatorUserId},
                off_shelf_reason = #{reason},
                updated_by = #{operatorUserId},
                updated_at = #{now}
            WHERE id = #{id} AND status = 'PUBLISHED'
            """)
    int offShelf(
            @Param("id") long id,
            @Param("operatorUserId") long operatorUserId,
            @Param("reason") String reason,
            @Param("now") LocalDateTime now
    );

    @Select("""
            <script>
            """ + BASE_SELECT + """
            WHERE a.status = 'PUBLISHED'
              AND (
                  (#{scene} = 'AUTOMOBILE' AND a.target_scope = 'AUTOMOBILE')
                  OR (
                      #{scene} = 'GENERAL'
                      AND (
                          a.target_scope = 'PLATFORM'
                          OR (
                              a.target_scope = 'VILLAGE'
                              AND #{villageId} IS NOT NULL
                              AND a.target_village_id = #{villageId}
                          )
                      )
                  )
              )
            ORDER BY a.published_at DESC, a.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AnnouncementRecord> selectPublic(
            @Param("scene") String scene,
            @Param("villageId") Long villageId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM announcement a
            WHERE a.status = 'PUBLISHED'
              AND (
                  (#{scene} = 'AUTOMOBILE' AND a.target_scope = 'AUTOMOBILE')
                  OR (
                      #{scene} = 'GENERAL'
                      AND (
                          a.target_scope = 'PLATFORM'
                          OR (
                              a.target_scope = 'VILLAGE'
                              AND #{villageId} IS NOT NULL
                              AND a.target_village_id = #{villageId}
                          )
                      )
                  )
              )
            </script>
            """)
    long countPublic(
            @Param("scene") String scene,
            @Param("villageId") Long villageId
    );

    @Select("""
            <script>
            """ + BASE_SELECT + """
            WHERE a.announcement_no = #{announcementNo}
              AND a.status = 'PUBLISHED'
              AND (
                  (#{scene} = 'AUTOMOBILE' AND a.target_scope = 'AUTOMOBILE')
                  OR (
                      #{scene} = 'GENERAL'
                      AND (
                          a.target_scope = 'PLATFORM'
                          OR (
                              a.target_scope = 'VILLAGE'
                              AND #{villageId} IS NOT NULL
                              AND a.target_village_id = #{villageId}
                          )
                      )
                  )
              )
            </script>
            """)
    AnnouncementRecord selectPublicByNo(
            @Param("announcementNo") String announcementNo,
            @Param("scene") String scene,
            @Param("villageId") Long villageId
    );

    @Select("""
            <script>
            """ + BASE_SELECT + """
            <where>
                <if test="keyword != null">AND (
                    a.announcement_no LIKE CONCAT('%', #{keyword}, '%')
                    OR a.title LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="status != null">AND a.status = #{status}</if>
                <if test="publisherType != null">AND a.publisher_type = #{publisherType}</if>
                <if test="scopeMode == 'ALL'"></if>
                <if test="scopeMode == 'PLATFORM'">AND a.publisher_type = 'PLATFORM'</if>
                <if test="scopeMode == 'AUTOMOBILE'">AND a.publisher_type = 'AUTOMOBILE'</if>
                <if test="scopeMode == 'VILLAGE'">
                    AND a.publisher_type = 'VILLAGE'
                    AND a.target_village_id IN
                    <foreach collection="villageIds" item="villageId" open="(" separator="," close=")">
                        #{villageId}
                    </foreach>
                </if>
                <if test="scopeMode == 'OWNER'">AND a.created_by = #{operatorUserId}</if>
            </where>
            ORDER BY a.updated_at DESC, a.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AnnouncementRecord> selectAdmin(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("publisherType") String publisherType,
            @Param("scopeMode") String scopeMode,
            @Param("villageIds") List<Long> villageIds,
            @Param("operatorUserId") long operatorUserId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM announcement a
            <where>
                <if test="keyword != null">AND (
                    a.announcement_no LIKE CONCAT('%', #{keyword}, '%')
                    OR a.title LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="status != null">AND a.status = #{status}</if>
                <if test="publisherType != null">AND a.publisher_type = #{publisherType}</if>
                <if test="scopeMode == 'ALL'"></if>
                <if test="scopeMode == 'PLATFORM'">AND a.publisher_type = 'PLATFORM'</if>
                <if test="scopeMode == 'AUTOMOBILE'">AND a.publisher_type = 'AUTOMOBILE'</if>
                <if test="scopeMode == 'VILLAGE'">
                    AND a.publisher_type = 'VILLAGE'
                    AND a.target_village_id IN
                    <foreach collection="villageIds" item="villageId" open="(" separator="," close=")">
                        #{villageId}
                    </foreach>
                </if>
                <if test="scopeMode == 'OWNER'">AND a.created_by = #{operatorUserId}</if>
            </where>
            </script>
            """)
    long countAdmin(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("publisherType") String publisherType,
            @Param("scopeMode") String scopeMode,
            @Param("villageIds") List<Long> villageIds,
            @Param("operatorUserId") long operatorUserId
    );

    @Insert("""
            INSERT IGNORE INTO announcement_read(announcement_id, user_id, read_at)
            VALUES (#{announcementId}, #{userId}, #{readAt})
            """)
    int markRead(
            @Param("announcementId") long announcementId,
            @Param("userId") long userId,
            @Param("readAt") LocalDateTime readAt
    );
}
