package com.yunshangdongshi.product.persistence;

import com.yunshangdongshi.product.domain.ProductCategoryRecord;
import com.yunshangdongshi.product.domain.ProductTagRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

public interface ProductDictionaryMapper {
    @Select("""
            SELECT id, parent_id, category_code, category_name, sort_order, status
            FROM product_category ORDER BY sort_order, id
            """)
    List<ProductCategoryRecord> listCategories();

    @Select("""
            SELECT id, parent_id, category_code, category_name, sort_order, status
            FROM product_category WHERE id = #{id}
            """)
    ProductCategoryRecord selectCategory(@Param("id") long id);

    @Select("""
            SELECT id, parent_id, category_code, category_name, sort_order, status
            FROM product_category WHERE category_code = #{code}
            """)
    ProductCategoryRecord selectCategoryByCode(@Param("code") String code);

    @Insert("""
            INSERT INTO product_category(parent_id, category_code, category_name, sort_order, status)
            VALUES (#{parentId}, #{categoryCode}, #{categoryName}, #{sortOrder}, #{status})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertCategory(ProductCategoryRecord category);

    @Update("""
            UPDATE product_category
            SET parent_id = #{parentId}, category_name = #{categoryName},
                sort_order = #{sortOrder}, status = #{status}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int updateCategory(
            @Param("id") long id,
            @Param("parentId") Long parentId,
            @Param("categoryName") String categoryName,
            @Param("sortOrder") int sortOrder,
            @Param("status") String status
    );

    @Select("""
            SELECT id, tag_code, tag_name, sort_order, status
            FROM product_tag ORDER BY sort_order, id
            """)
    List<ProductTagRecord> listTags();

    @Select("""
            SELECT id, tag_code, tag_name, sort_order, status
            FROM product_tag WHERE id = #{id}
            """)
    ProductTagRecord selectTag(@Param("id") long id);

    @Select("""
            SELECT id, tag_code, tag_name, sort_order, status
            FROM product_tag WHERE tag_code = #{code}
            """)
    ProductTagRecord selectTagByCode(@Param("code") String code);

    @Insert("""
            INSERT INTO product_tag(tag_code, tag_name, sort_order, status, created_by)
            VALUES (#{tagCode}, #{tagName}, #{sortOrder}, #{status}, #{createdBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertTag(ProductTagRecord tag);

    @Update("""
            UPDATE product_tag
            SET tag_name = #{tagName}, sort_order = #{sortOrder},
                status = #{status}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int updateTag(
            @Param("id") long id,
            @Param("tagName") String tagName,
            @Param("sortOrder") int sortOrder,
            @Param("status") String status
    );
}

