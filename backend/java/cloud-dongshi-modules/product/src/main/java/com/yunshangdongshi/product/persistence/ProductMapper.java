package com.yunshangdongshi.product.persistence;

import com.yunshangdongshi.product.domain.ProductRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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
                   purchase_limit, status, created_by
            FROM product WHERE id = #{id}
            """)
    ProductRecord selectById(@Param("id") long id);

    @Select("""
            SELECT id, product_no, village_id, category_id, name, subtitle, description,
                   origin, package_description, sale_price, unit, stock_quantity,
                   purchase_limit, status, created_by
            FROM product
            WHERE village_id = #{villageId} AND status = 'ON_SALE'
            ORDER BY id DESC
            """)
    List<ProductRecord> selectOnSale(@Param("villageId") long villageId);

    @Update("UPDATE product SET status = #{status}, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int updateStatus(@Param("id") long id, @Param("status") String status);

    @Insert("INSERT INTO product_tag_relation(product_id, tag_id) VALUES (#{productId}, #{tagId})")
    int insertTagRelation(@Param("productId") long productId, @Param("tagId") long tagId);

    @Select("SELECT tag_id FROM product_tag_relation WHERE product_id = #{productId} ORDER BY tag_id")
    List<Long> selectTagIds(@Param("productId") long productId);
    @Insert("INSERT IGNORE INTO product_favorite(user_id, product_id) VALUES (#{userId}, #{productId})")
    int favorite(@Param("userId") long userId, @Param("productId") long productId);
}

