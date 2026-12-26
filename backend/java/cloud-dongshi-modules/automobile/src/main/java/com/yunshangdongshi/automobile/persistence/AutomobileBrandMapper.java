package com.yunshangdongshi.automobile.persistence;

import com.yunshangdongshi.automobile.domain.AutomobileBrandRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface AutomobileBrandMapper {
    @Insert("""
            INSERT INTO automobile_brand(
                brand_no, brand_name, brand_group, sort_order, status, created_by
            ) VALUES (
                #{brandNo}, #{brandName}, #{brandGroup}, #{sortOrder}, #{status}, #{createdBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AutomobileBrandRecord brand);

    @Select("""
            SELECT id, brand_no, brand_name, brand_group, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_brand WHERE brand_no = #{brandNo}
            """)
    AutomobileBrandRecord selectByNo(@Param("brandNo") String brandNo);

    @Select("""
            SELECT id, brand_no, brand_name, brand_group, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_brand WHERE id = #{id}
            """)
    AutomobileBrandRecord selectById(@Param("id") long id);

    @Select("""
            SELECT id, brand_no, brand_name, brand_group, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_brand WHERE brand_name = #{brandName}
            """)
    AutomobileBrandRecord selectByName(@Param("brandName") String brandName);

    @Select("""
            SELECT id, brand_no, brand_name, brand_group, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_brand
            WHERE brand_group = 'GAC'
            ORDER BY sort_order, id
            """)
    List<AutomobileBrandRecord> selectAllAdmin();

    @Select("""
            SELECT id, brand_no, brand_name, brand_group, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_brand
            WHERE brand_group = 'GAC' AND status = 'ACTIVE'
            ORDER BY sort_order, id
            """)
    List<AutomobileBrandRecord> selectActive();

    @Update("""
            UPDATE automobile_brand
            SET brand_name = #{brandName},
                sort_order = #{sortOrder},
                status = #{status},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE brand_no = #{brandNo} AND brand_group = 'GAC'
            """)
    int update(
            @Param("brandNo") String brandNo,
            @Param("brandName") String brandName,
            @Param("sortOrder") int sortOrder,
            @Param("status") String status
    );
}
