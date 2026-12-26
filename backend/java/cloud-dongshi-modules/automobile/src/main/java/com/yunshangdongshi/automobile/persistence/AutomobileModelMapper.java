package com.yunshangdongshi.automobile.persistence;

import com.yunshangdongshi.automobile.domain.AutomobileModelRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface AutomobileModelMapper {
    @Insert("""
            INSERT INTO automobile_model(
                model_no, brand_id, category_code, model_name, summary,
                description, parameters_json, status, sort_order, created_by
            ) VALUES (
                #{modelNo}, #{brandId}, #{categoryCode}, #{modelName}, #{summary},
                #{description}, #{parametersJson}, 'DRAFT', #{sortOrder}, #{createdBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AutomobileModelRecord model);

    @Select("""
            SELECT m.id, m.model_no, m.brand_id, b.brand_no, b.brand_name,
                   b.status AS brand_status, m.category_code, m.model_name,
                   m.summary, m.description, m.parameters_json, m.status,
                   m.sort_order, m.created_by, m.published_at, m.off_shelf_at,
                   m.created_at, m.updated_at
            FROM automobile_model m
            JOIN automobile_brand b ON b.id = m.brand_id
            WHERE m.model_no = #{modelNo}
            """)
    AutomobileModelRecord selectByNo(@Param("modelNo") String modelNo);

    @Select("""
            SELECT m.id, m.model_no, m.brand_id, b.brand_no, b.brand_name,
                   b.status AS brand_status, m.category_code, m.model_name,
                   m.summary, m.description, m.parameters_json, m.status,
                   m.sort_order, m.created_by, m.published_at, m.off_shelf_at,
                   m.created_at, m.updated_at
            FROM automobile_model m
            JOIN automobile_brand b ON b.id = m.brand_id
            WHERE m.id = #{id}
            """)
    AutomobileModelRecord selectById(@Param("id") long id);

    @Select("""
            SELECT id, model_no, brand_id, category_code, model_name, summary,
                   description, parameters_json, status, sort_order, created_by,
                   published_at, off_shelf_at, created_at, updated_at
            FROM automobile_model
            WHERE brand_id = #{brandId} AND model_name = #{modelName}
            """)
    AutomobileModelRecord selectByBrandAndName(
            @Param("brandId") long brandId,
            @Param("modelName") String modelName
    );

    @Update("""
            UPDATE automobile_model
            SET brand_id = #{brandId},
                category_code = #{categoryCode},
                model_name = #{modelName},
                summary = #{summary},
                description = #{description},
                parameters_json = #{parametersJson},
                sort_order = #{sortOrder},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id}
            """)
    int update(
            @Param("id") long id,
            @Param("brandId") long brandId,
            @Param("categoryCode") String categoryCode,
            @Param("modelName") String modelName,
            @Param("summary") String summary,
            @Param("description") String description,
            @Param("parametersJson") String parametersJson,
            @Param("sortOrder") int sortOrder
    );

    @Update("""
            UPDATE automobile_model
            SET status = 'ON_SHELF',
                published_at = COALESCE(published_at, #{now}),
                off_shelf_at = NULL,
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id}
            """)
    int markOnShelf(@Param("id") long id, @Param("now") LocalDateTime now);

    @Update("""
            UPDATE automobile_model
            SET status = 'OFF_SHELF',
                off_shelf_at = #{now},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND status = 'ON_SHELF'
            """)
    int markOffShelf(@Param("id") long id, @Param("now") LocalDateTime now);

    @Select("""
            <script>
            SELECT m.id, m.model_no, m.brand_id, b.brand_no, b.brand_name,
                   b.status AS brand_status, m.category_code, m.model_name,
                   m.summary, m.description, m.parameters_json, m.status,
                   m.sort_order, m.created_by, m.published_at, m.off_shelf_at,
                   m.created_at, m.updated_at
            FROM automobile_model m
            JOIN automobile_brand b ON b.id = m.brand_id
            WHERE m.status = 'ON_SHELF' AND b.status = 'ACTIVE'
            <if test="keyword != null">AND (
                m.model_name LIKE CONCAT('%', #{keyword}, '%')
                OR b.brand_name LIKE CONCAT('%', #{keyword}, '%')
                OR m.summary LIKE CONCAT('%', #{keyword}, '%')
            )</if>
            <if test="brandId != null">AND m.brand_id = #{brandId}</if>
            <if test="categoryCode != null">AND m.category_code = #{categoryCode}</if>
            ORDER BY m.sort_order, m.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileModelRecord> selectPublic(
            @Param("keyword") String keyword,
            @Param("brandId") Long brandId,
            @Param("categoryCode") String categoryCode,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_model m
            JOIN automobile_brand b ON b.id = m.brand_id
            WHERE m.status = 'ON_SHELF' AND b.status = 'ACTIVE'
            <if test="keyword != null">AND (
                m.model_name LIKE CONCAT('%', #{keyword}, '%')
                OR b.brand_name LIKE CONCAT('%', #{keyword}, '%')
                OR m.summary LIKE CONCAT('%', #{keyword}, '%')
            )</if>
            <if test="brandId != null">AND m.brand_id = #{brandId}</if>
            <if test="categoryCode != null">AND m.category_code = #{categoryCode}</if>
            </script>
            """)
    long countPublic(
            @Param("keyword") String keyword,
            @Param("brandId") Long brandId,
            @Param("categoryCode") String categoryCode
    );

    @Select("""
            <script>
            SELECT m.id, m.model_no, m.brand_id, b.brand_no, b.brand_name,
                   b.status AS brand_status, m.category_code, m.model_name,
                   m.summary, m.description, m.parameters_json, m.status,
                   m.sort_order, m.created_by, m.published_at, m.off_shelf_at,
                   m.created_at, m.updated_at
            FROM automobile_model m
            JOIN automobile_brand b ON b.id = m.brand_id
            <where>
                <if test="keyword != null">AND (
                    m.model_name LIKE CONCAT('%', #{keyword}, '%')
                    OR b.brand_name LIKE CONCAT('%', #{keyword}, '%')
                    OR m.summary LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="brandId != null">AND m.brand_id = #{brandId}</if>
                <if test="categoryCode != null">AND m.category_code = #{categoryCode}</if>
                <if test="status != null">AND m.status = #{status}</if>
            </where>
            ORDER BY m.sort_order, m.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AutomobileModelRecord> selectAdmin(
            @Param("keyword") String keyword,
            @Param("brandId") Long brandId,
            @Param("categoryCode") String categoryCode,
            @Param("status") String status,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM automobile_model m
            JOIN automobile_brand b ON b.id = m.brand_id
            <where>
                <if test="keyword != null">AND (
                    m.model_name LIKE CONCAT('%', #{keyword}, '%')
                    OR b.brand_name LIKE CONCAT('%', #{keyword}, '%')
                    OR m.summary LIKE CONCAT('%', #{keyword}, '%')
                )</if>
                <if test="brandId != null">AND m.brand_id = #{brandId}</if>
                <if test="categoryCode != null">AND m.category_code = #{categoryCode}</if>
                <if test="status != null">AND m.status = #{status}</if>
            </where>
            </script>
            """)
    long countAdmin(
            @Param("keyword") String keyword,
            @Param("brandId") Long brandId,
            @Param("categoryCode") String categoryCode,
            @Param("status") String status
    );

    @Select("""
            SELECT DISTINCT m.category_code
            FROM automobile_model m
            JOIN automobile_brand b ON b.id = m.brand_id
            WHERE m.status = 'ON_SHELF' AND b.status = 'ACTIVE'
            ORDER BY m.category_code
            """)
    List<String> selectPublicCategories();
}
