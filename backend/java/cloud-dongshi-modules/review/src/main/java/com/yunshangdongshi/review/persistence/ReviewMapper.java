package com.yunshangdongshi.review.persistence;

import com.yunshangdongshi.review.domain.ProductReviewRecord;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

public interface ReviewMapper {
    @Select("""
            SELECT id, order_item_id, product_id, user_id, village_id, rating, content,
                   status, published_at, moderated_by, moderated_at, moderation_reason,
                   deleted_at, deleted_by, created_at, updated_at
            FROM product_review WHERE order_item_id = #{orderItemId}
            """)
    ProductReviewRecord selectByOrderItemId(@Param("orderItemId") long orderItemId);

    @Select("""
            SELECT id, order_item_id, product_id, user_id, village_id, rating, content,
                   status, published_at, moderated_by, moderated_at, moderation_reason,
                   deleted_at, deleted_by, created_at, updated_at
            FROM product_review WHERE id = #{id}
            """)
    ProductReviewRecord selectById(@Param("id") long id);

    @Select("SELECT CURRENT_TIMESTAMP")
    LocalDateTime currentTimestamp();

    @Insert("""
            INSERT INTO product_review(
                order_item_id, product_id, user_id, village_id, rating, content, status, published_at
            ) VALUES (
                #{orderItemId}, #{productId}, #{userId}, #{villageId}, #{rating}, #{content}, #{status},
                CASE WHEN #{status} = 'PUBLISHED' THEN CURRENT_TIMESTAMP ELSE NULL END
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ProductReviewRecord review);

    @Update("""
            UPDATE product_review
            SET rating = #{rating},
                content = #{content},
                status = #{status},
                published_at = CASE WHEN #{status} = 'PUBLISHED' THEN CURRENT_TIMESTAMP ELSE NULL END,
                moderated_by = NULL,
                moderated_at = NULL,
                moderation_reason = NULL,
                deleted_at = NULL,
                deleted_by = NULL,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'DELETED'
            """)
    int republish(
            @Param("id") long id,
            @Param("rating") int rating,
            @Param("content") String content,
            @Param("status") String status
    );

    @Update("""
            UPDATE product_review
            SET rating = #{rating}, content = #{content}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'PUBLISHED'
            """)
    int updateContent(
            @Param("id") long id,
            @Param("rating") int rating,
            @Param("content") String content
    );

    @Update("""
            UPDATE product_review
            SET status = 'PUBLISHED',
                published_at = COALESCE(published_at, CURRENT_TIMESTAMP),
                moderated_by = #{moderatedBy},
                moderated_at = CURRENT_TIMESTAMP,
                moderation_reason = #{reason},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'PENDING_REVIEW'
            """)
    int approve(
            @Param("id") long id,
            @Param("moderatedBy") long moderatedBy,
            @Param("reason") String reason
    );

    @Update("""
            UPDATE product_review
            SET status = 'REJECTED',
                moderated_by = #{moderatedBy},
                moderated_at = CURRENT_TIMESTAMP,
                moderation_reason = #{reason},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'PENDING_REVIEW'
            """)
    int reject(
            @Param("id") long id,
            @Param("moderatedBy") long moderatedBy,
            @Param("reason") String reason
    );

    @Update("""
            UPDATE product_review
            SET status = 'DELETED',
                deleted_at = CURRENT_TIMESTAMP,
                deleted_by = #{userId},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND user_id = #{userId} AND status <> 'DELETED'
            """)
    int softDelete(@Param("id") long id, @Param("userId") long userId);

    @Insert("INSERT INTO product_review_image(review_id, file_no, sort_order) VALUES (#{reviewId}, #{fileNo}, #{sortOrder})")
    int insertImage(@Param("reviewId") long reviewId, @Param("fileNo") String fileNo, @Param("sortOrder") int sortOrder);

    @Delete("DELETE FROM product_review_image WHERE review_id = #{reviewId}")
    int deleteImages(@Param("reviewId") long reviewId);

    @Select("SELECT file_no FROM product_review_image WHERE review_id = #{reviewId} ORDER BY sort_order")
    List<String> selectImages(@Param("reviewId") long reviewId);

    @Insert("""
            INSERT INTO product_review_audit(
                review_id, action_code, content_snapshot, rating_snapshot,
                image_snapshot, operator_user_id, reason
            ) VALUES (
                #{reviewId}, #{actionCode}, #{content}, #{rating}, #{images}, #{operatorUserId}, #{reason}
            )
            """)
    int insertAudit(
            @Param("reviewId") long reviewId,
            @Param("actionCode") String actionCode,
            @Param("content") String content,
            @Param("rating") int rating,
            @Param("images") String images,
            @Param("operatorUserId") long operatorUserId,
            @Param("reason") String reason
    );

    @Select("""
            SELECT id, order_item_id, product_id, user_id, village_id, rating, content,
                   status, published_at, moderated_by, moderated_at, moderation_reason,
                   deleted_at, deleted_by, created_at, updated_at
            FROM product_review
            WHERE product_id = #{productId} AND status = 'PUBLISHED' AND deleted_at IS NULL
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<ProductReviewRecord> listPublishedByProduct(@Param("productId") long productId, @Param("limit") int limit);

    @Select("""
            SELECT id, order_item_id, product_id, user_id, village_id, rating, content,
                   status, published_at, moderated_by, moderated_at, moderation_reason,
                   deleted_at, deleted_by, created_at, updated_at
            FROM product_review
            WHERE user_id = #{userId} AND status <> 'DELETED'
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<ProductReviewRecord> listByUser(@Param("userId") long userId, @Param("limit") int limit);

    @Select("""
            SELECT id, order_item_id, product_id, user_id, village_id, rating, content,
                   status, published_at, moderated_by, moderated_at, moderation_reason,
                   deleted_at, deleted_by, created_at, updated_at
            FROM product_review
            WHERE village_id = #{villageId}
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<ProductReviewRecord> listByVillage(
            @Param("villageId") long villageId,
            @Param("status") String status,
            @Param("limit") int limit
    );
}
