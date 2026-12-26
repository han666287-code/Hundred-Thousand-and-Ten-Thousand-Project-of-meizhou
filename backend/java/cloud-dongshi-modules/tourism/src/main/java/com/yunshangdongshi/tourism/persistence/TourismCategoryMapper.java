package com.yunshangdongshi.tourism.persistence;

import com.yunshangdongshi.tourism.domain.TourismCategoryRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface TourismCategoryMapper {
    @Insert("""
            INSERT INTO tourism_category(
                category_code, category_name, sort_order, status,
                created_by, created_at, updated_at
            ) VALUES (
                #{categoryCode}, #{categoryName}, #{sortOrder}, #{status},
                #{createdBy}, #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TourismCategoryRecord category);

    @Select("""
            SELECT id, category_code, category_name, sort_order, status,
                   created_by, created_at, updated_at
            FROM tourism_category
            WHERE category_code = #{categoryCode}
            """)
    TourismCategoryRecord selectByCode(@Param("categoryCode") String categoryCode);

    @Select("""
            SELECT id, category_code, category_name, sort_order, status,
                   created_by, created_at, updated_at
            FROM tourism_category
            WHERE id = #{id}
            """)
    TourismCategoryRecord selectById(@Param("id") long id);

    @Select("""
            SELECT id, category_code, category_name, sort_order, status,
                   created_by, created_at, updated_at
            FROM tourism_category
            WHERE category_name = #{categoryName}
            """)
    TourismCategoryRecord selectByName(@Param("categoryName") String categoryName);

    @Select("""
            SELECT id, category_code, category_name, sort_order, status,
                   created_by, created_at, updated_at
            FROM tourism_category
            WHERE status = 'ACTIVE'
            ORDER BY sort_order, id
            """)
    List<TourismCategoryRecord> selectActive();

    @Select("""
            SELECT id, category_code, category_name, sort_order, status,
                   created_by, created_at, updated_at
            FROM tourism_category
            ORDER BY sort_order, id
            """)
    List<TourismCategoryRecord> selectAll();

    @Update("""
            UPDATE tourism_category
            SET category_name = #{categoryName},
                sort_order = #{sortOrder},
                status = #{status},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id}
            """)
    int update(
            @Param("id") long id,
            @Param("categoryName") String categoryName,
            @Param("sortOrder") int sortOrder,
            @Param("status") String status
    );
}
