package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.InboxItemRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface MessageInboxMapper {
    String UNION_SELECT = """
            SELECT 'BUSINESS' AS item_type,
                   m.message_no AS item_no,
                   m.title AS title,
                   m.content AS content,
                   '业务消息' AS publisher_name,
                   m.business_type AS business_type,
                   m.business_no AS business_no,
                   m.link_path AS link_path,
                   m.status AS read_status,
                   m.created_at AS created_at,
                   m.read_at AS read_at
            FROM user_message m
            WHERE m.user_id = #{userId}
            UNION ALL
            SELECT 'ANNOUNCEMENT' AS item_type,
                   a.announcement_no AS item_no,
                   a.title AS title,
                   a.content AS content,
                   a.publisher_name AS publisher_name,
                   'ANNOUNCEMENT' AS business_type,
                   a.announcement_no AS business_no,
                   NULL AS link_path,
                   CASE WHEN ar.id IS NULL THEN 'UNREAD' ELSE 'READ' END AS read_status,
                   a.published_at AS created_at,
                   ar.read_at AS read_at
            FROM announcement a
            LEFT JOIN announcement_read ar
              ON ar.announcement_id = a.id
             AND ar.user_id = #{userId}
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
            """;

    @Select("""
            <script>
            SELECT * FROM (
            """ + UNION_SELECT + """
            ) inbox
            ORDER BY created_at DESC, item_no DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<InboxItemRecord> selectInbox(
            @Param("userId") long userId,
            @Param("scene") String scene,
            @Param("villageId") Long villageId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*) FROM (
            """ + UNION_SELECT + """
            ) inbox
            </script>
            """)
    long countInbox(
            @Param("userId") long userId,
            @Param("scene") String scene,
            @Param("villageId") Long villageId
    );

    @Select("""
            <script>
            SELECT COUNT(*) FROM (
            """ + UNION_SELECT + """
            ) inbox
            WHERE inbox.read_status = 'UNREAD'
            </script>
            """)
    long countUnread(
            @Param("userId") long userId,
            @Param("scene") String scene,
            @Param("villageId") Long villageId
    );
}
