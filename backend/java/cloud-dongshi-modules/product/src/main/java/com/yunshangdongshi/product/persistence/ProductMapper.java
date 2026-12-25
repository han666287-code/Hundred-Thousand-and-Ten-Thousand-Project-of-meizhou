package com.yunshangdongshi.product.persistence;

import com.yunshangdongshi.product.domain.ProductRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface ProductMapper {
    @Insert("""
            INSERT INTO product(
                product_no, village_id, category_id, name, subtitle, description,
                origin, package_description, sale_price, unit, stock_quantity,
                purchase_limit, status, created_by
            ) VALUES (
                #{productNo}, #{villageId}, #{categoryId}, #{name}, #{subtitle}, #{description},
                #{origin}, #{packageDescription}, #{salePrice}, #{unit}, #{stockQuantity},
                #{purchaseLimit}, 'DRAFT', #{createdBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ProductRecord product);

    @Select("""
            SELECT id, product_no, village_id, category_id, name, subtitle, description,
                   origin, package_description, sale_price, unit, stock_quantity,
                   purchase_limit, status, created_by, scheduled_on_at, scheduled_off_at,
                   scheduled_by, moderation_reason, moderated_by, moderated_at
            FROM product WHERE id = #{id}
            """)
    ProductRecord selectById(@Param("id") long id);

    @Select("""
            SELECT id, product_no, village_id, category_id, name, subtitle, description,
                   origin, package_description, sale_price, unit, stock_quantity,
                   purchase_limit, status, created_by, scheduled_on_at, scheduled_off_at,
                   scheduled_by, moderation_reason, moderated_by, moderated_at
            FROM product
            WHERE village_id = #{villageId} AND status = 'ON_SALE'
            ORDER BY id DESC
            """)
    List<ProductRecord> selectOnSale(@Param("villageId") long villageId);

    @Select("""
            <script>
            SELECT id, product_no, village_id, category_id, name, subtitle, description,
                   origin, package_description, sale_price, unit, stock_quantity,
                   purchase_limit, status, created_by, scheduled_on_at, scheduled_off_at,
                   scheduled_by, moderation_reason, moderated_by, moderated_at
            FROM product
            <where>
                <if test="villageId != null">AND village_id = #{villageId}</if>
                <if test="status != null">AND status = #{status}</if>
            </where>
            ORDER BY id DESC
            LIMIT #{limit}
            </script>
            """)
    List<ProductRecord> selectForAdmin(
            @Param("villageId") Long villageId,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Select("""
            SELECT id FROM product
            WHERE status = 'SCHEDULED' AND scheduled_on_at IS NOT NULL AND scheduled_on_at <= #{now}
            ORDER BY scheduled_on_at, id
            LIMIT #{limit}
            """)
    List<Long> selectDueScheduledOn(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Select("""
            SELECT id FROM product
            WHERE status = 'ON_SALE' AND scheduled_off_at IS NOT NULL AND scheduled_off_at <= #{now}
            ORDER BY scheduled_off_at, id
            LIMIT #{limit}
            """)
    List<Long> selectDueScheduledOff(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Update("UPDATE product SET status = #{status}, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int updateStatus(@Param("id") long id, @Param("status") String status);

    @Update("""
            UPDATE product
            SET status = #{status},
                scheduled_on_at = #{scheduledOnAt},
                scheduled_off_at = #{scheduledOffAt},
                scheduled_by = #{scheduledBy},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = #{expectedStatus}
            """)
    int updateSchedule(
            @Param("id") long id,
            @Param("status") String status,
            @Param("scheduledOnAt") LocalDateTime scheduledOnAt,
            @Param("scheduledOffAt") LocalDateTime scheduledOffAt,
            @Param("scheduledBy") Long scheduledBy,
            @Param("expectedStatus") String expectedStatus
    );

    @Update("""
            UPDATE product
            SET status = 'ON_SALE',
                scheduled_on_at = NULL,
                scheduled_off_at = CASE
                    WHEN scheduled_off_at IS NOT NULL AND scheduled_off_at <= #{now} THEN NULL
                    ELSE scheduled_off_at
                END,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = #{expectedStatus}
            """)
    int updatePublished(
            @Param("id") long id,
            @Param("expectedStatus") String expectedStatus,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE product
            SET status = 'ON_SALE',
                scheduled_on_at = NULL,
                scheduled_off_at = NULL,
                scheduled_by = NULL,
                moderation_reason = #{reason},
                moderated_by = #{moderatedBy},
                moderated_at = #{moderatedAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'PENDING_REVIEW'
            """)
    int approveModeration(
            @Param("id") long id,
            @Param("reason") String reason,
            @Param("moderatedBy") long moderatedBy,
            @Param("moderatedAt") LocalDateTime moderatedAt
    );

    @Update("""
            UPDATE product
            SET status = #{status},
                scheduled_on_at = NULL,
                scheduled_off_at = NULL,
                scheduled_by = NULL,
                moderation_reason = #{reason},
                moderated_by = #{moderatedBy},
                moderated_at = #{moderatedAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = #{expectedStatus}
            """)
    int updateModerationStatus(
            @Param("id") long id,
            @Param("status") String status,
            @Param("reason") String reason,
            @Param("moderatedBy") long moderatedBy,
            @Param("moderatedAt") LocalDateTime moderatedAt,
            @Param("expectedStatus") String expectedStatus
    );

    @Update("""
            UPDATE product
            SET status = 'SUSPENDED',
                scheduled_on_at = NULL,
                scheduled_off_at = NULL,
                scheduled_by = NULL,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'ON_SALE'
              AND scheduled_off_at IS NOT NULL AND scheduled_off_at <= #{now}
            """)
    int applyScheduledOff(
            @Param("id") long id,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE product
            SET status = 'PENDING_REVIEW',
                scheduled_on_at = NULL,
                scheduled_off_at = NULL,
                scheduled_by = NULL,
                moderation_reason = #{reason},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = #{expectedStatus}
            """)
    int moveToReview(
            @Param("id") long id,
            @Param("expectedStatus") String expectedStatus,
            @Param("reason") String reason
    );

    @Insert("INSERT INTO product_tag_relation(product_id, tag_id) VALUES (#{productId}, #{tagId})")
    int insertTagRelation(@Param("productId") long productId, @Param("tagId") long tagId);

    @Select("SELECT tag_id FROM product_tag_relation WHERE product_id = #{productId} ORDER BY tag_id")
    List<Long> selectTagIds(@Param("productId") long productId);
    @Insert("INSERT IGNORE INTO product_favorite(user_id, product_id) VALUES (#{userId}, #{productId})")
    int favorite(@Param("userId") long userId, @Param("productId") long productId);
}

