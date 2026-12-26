package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.ShareLinkRecord;
import com.yunshangdongshi.system.domain.ShareOrderAttributionRecord;
import com.yunshangdongshi.system.domain.ShareVisitRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface ShareMapper {
    String LINK_SELECT = """
            SELECT l.id, l.share_code, l.sharer_user_id, l.target_type,
                   l.target_id, l.target_no, l.target_name, l.village_id,
                   l.source, l.status, l.disabled_at, l.disabled_by_user_id,
                   l.created_at, l.updated_at,
                   (SELECT COUNT(*) FROM share_visit v
                    WHERE v.share_link_id = l.id) AS visit_count,
                   (SELECT COUNT(*) FROM share_order_attribution a
                    WHERE a.share_link_id = l.id) AS attribution_count
            FROM share_link l
            """;

    @Insert("""
            INSERT INTO share_link(
                share_code, sharer_user_id, target_type, target_id, target_no,
                target_name, village_id, source, status, created_at, updated_at
            ) VALUES (
                #{shareCode}, #{sharerUserId}, #{targetType}, #{targetId}, #{targetNo},
                #{targetName}, #{villageId}, #{source}, 'ACTIVE',
                #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertLink(ShareLinkRecord link);

    @Select(LINK_SELECT + " WHERE l.share_code = #{shareCode}")
    ShareLinkRecord selectByCode(@Param("shareCode") String shareCode);

    @Select("""
            SELECT id, share_code, sharer_user_id, target_type, target_id,
                   target_no, target_name, village_id, source, status,
                   disabled_at, disabled_by_user_id, created_at, updated_at
            FROM share_link
            WHERE share_code = #{shareCode}
            FOR UPDATE
            """)
    ShareLinkRecord selectByCodeForUpdate(@Param("shareCode") String shareCode);

    @Update("""
            UPDATE share_link
            SET status = 'DISABLED',
                disabled_at = #{disabledAt},
                disabled_by_user_id = #{operatorUserId},
                updated_at = #{disabledAt}
            WHERE id = #{id} AND status = 'ACTIVE'
            """)
    int disable(
            @Param("id") long id,
            @Param("operatorUserId") long operatorUserId,
            @Param("disabledAt") LocalDateTime disabledAt
    );

    @Select("""
            <script>
            """ + LINK_SELECT + """
            <where>
                <if test="targetType != null">AND l.target_type = #{targetType}</if>
                <if test="targetId != null">AND l.target_id = #{targetId}</if>
                <if test="villageId != null">AND l.village_id = #{villageId}</if>
                <if test="status != null">AND l.status = #{status}</if>
                <if test="restrictVillages">
                    AND l.village_id IN
                    <foreach collection="villageIds" item="villageIdItem"
                             open="(" separator="," close=")">
                        #{villageIdItem}
                    </foreach>
                </if>
            </where>
            ORDER BY l.created_at DESC, l.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ShareLinkRecord> selectAdmin(
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("villageId") Long villageId,
            @Param("status") String status,
            @Param("restrictVillages") boolean restrictVillages,
            @Param("villageIds") List<Long> villageIds,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM share_link l
            <where>
                <if test="targetType != null">AND l.target_type = #{targetType}</if>
                <if test="targetId != null">AND l.target_id = #{targetId}</if>
                <if test="villageId != null">AND l.village_id = #{villageId}</if>
                <if test="status != null">AND l.status = #{status}</if>
                <if test="restrictVillages">
                    AND l.village_id IN
                    <foreach collection="villageIds" item="villageIdItem"
                             open="(" separator="," close=")">
                        #{villageIdItem}
                    </foreach>
                </if>
            </where>
            </script>
            """)
    long countAdmin(
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("villageId") Long villageId,
            @Param("status") String status,
            @Param("restrictVillages") boolean restrictVillages,
            @Param("villageIds") List<Long> villageIds
    );

    @Insert("""
            INSERT INTO share_visit(
                visit_no, share_link_id, share_code, visitor_user_id, visited_at
            ) VALUES (
                #{visitNo}, #{shareLinkId}, #{shareCode}, #{visitorUserId}, #{visitedAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertVisit(ShareVisitRecord visit);

    @Select("""
            SELECT id, visit_no, share_link_id, share_code, visitor_user_id, visited_at
            FROM share_visit
            WHERE share_code = #{shareCode}
            ORDER BY visited_at DESC, id DESC
            LIMIT #{limit}
            """)
    List<ShareVisitRecord> selectVisits(
            @Param("shareCode") String shareCode,
            @Param("limit") int limit
    );

    @Select("""
            SELECT id, attribution_no, share_link_id, share_code, sharer_user_id,
                   order_no, order_user_id, village_id, target_type, target_id,
                   target_no, source, attributed_at
            FROM share_order_attribution
            WHERE order_no = #{orderNo}
            """)
    ShareOrderAttributionRecord selectAttributionByOrderNo(
            @Param("orderNo") String orderNo
    );

    @Insert("""
            INSERT IGNORE INTO share_order_attribution(
                attribution_no, share_link_id, share_code, sharer_user_id,
                order_no, order_user_id, village_id, target_type, target_id,
                target_no, source, attributed_at
            ) VALUES (
                #{attributionNo}, #{shareLinkId}, #{shareCode}, #{sharerUserId},
                #{orderNo}, #{orderUserId}, #{villageId}, #{targetType}, #{targetId},
                #{targetNo}, #{source}, #{attributedAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertAttributionIgnore(ShareOrderAttributionRecord attribution);

    @Select("""
            SELECT id, attribution_no, share_link_id, share_code, sharer_user_id,
                   order_no, order_user_id, village_id, target_type, target_id,
                   target_no, source, attributed_at
            FROM share_order_attribution
            WHERE share_code = #{shareCode}
            ORDER BY attributed_at DESC, id DESC
            LIMIT #{limit}
            """)
    List<ShareOrderAttributionRecord> selectAttributions(
            @Param("shareCode") String shareCode,
            @Param("limit") int limit
    );
}
