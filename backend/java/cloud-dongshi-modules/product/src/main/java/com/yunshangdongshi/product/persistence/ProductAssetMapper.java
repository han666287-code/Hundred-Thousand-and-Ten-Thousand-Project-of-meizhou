package com.yunshangdongshi.product.persistence;

import com.yunshangdongshi.product.domain.ProductMediaRecord;
import com.yunshangdongshi.product.domain.ProductQualificationRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

public interface ProductAssetMapper {
    @Select("""
            SELECT id, product_id, file_no, sort_order, created_by, created_at
            FROM product_media WHERE product_id = #{productId}
            ORDER BY sort_order, id
            """)
    List<ProductMediaRecord> listMedia(@Param("productId") long productId);

    @Delete("DELETE FROM product_media WHERE product_id = #{productId}")
    int deleteMedia(@Param("productId") long productId);

    @Insert("""
            INSERT INTO product_media(product_id, file_no, sort_order, created_by)
            VALUES (#{productId}, #{fileNo}, #{sortOrder}, #{createdBy})
            """)
    int insertMedia(
            @Param("productId") long productId,
            @Param("fileNo") String fileNo,
            @Param("sortOrder") int sortOrder,
            @Param("createdBy") long createdBy
    );

    @Select("SELECT COUNT(*) FROM product_media WHERE product_id = #{productId}")
    int countMedia(@Param("productId") long productId);

    @Insert("""
            INSERT INTO product_qualification(
                product_id, village_id, qualification_name, file_no, status, submitted_by
            ) VALUES (
                #{productId}, #{villageId}, #{qualificationName}, #{fileNo}, 'PENDING', #{submittedBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertQualification(ProductQualificationRecord record);

    @Select("""
            SELECT id, product_id, village_id, qualification_name, file_no, status,
                   submitted_by, reviewed_by, reviewed_at, reject_reason, created_at, updated_at
            FROM product_qualification WHERE id = #{id}
            """)
    ProductQualificationRecord selectQualification(@Param("id") long id);

    @Select("""
            SELECT id, product_id, village_id, qualification_name, file_no, status,
                   submitted_by, reviewed_by, reviewed_at, reject_reason, created_at, updated_at
            FROM product_qualification
            WHERE product_id = #{productId}
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            """)
    List<ProductQualificationRecord> listQualifications(
            @Param("productId") long productId,
            @Param("status") String status
    );

    @Update("""
            UPDATE product_qualification
            SET status = #{status}, reviewed_by = #{reviewedBy}, reviewed_at = CURRENT_TIMESTAMP,
                reject_reason = #{rejectReason}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = 'PENDING'
            """)
    int reviewQualification(
            @Param("id") long id,
            @Param("status") String status,
            @Param("reviewedBy") long reviewedBy,
            @Param("rejectReason") String rejectReason
    );
}
