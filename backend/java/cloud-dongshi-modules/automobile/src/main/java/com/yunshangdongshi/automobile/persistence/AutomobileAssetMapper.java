package com.yunshangdongshi.automobile.persistence;

import com.yunshangdongshi.automobile.domain.AutomobileModelColorRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelImageRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelVersionRecord;
import com.yunshangdongshi.automobile.domain.AutomobilePriceRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface AutomobileAssetMapper {
    @Delete("DELETE FROM automobile_model_image WHERE model_id = #{modelId}")
    int deleteImages(@Param("modelId") long modelId);

    @Insert("""
            INSERT INTO automobile_model_image(model_id, file_no, sort_order, created_by)
            VALUES (#{modelId}, #{fileNo}, #{sortOrder}, #{createdBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertImage(AutomobileModelImageRecord image);

    @Select("""
            SELECT id, model_id, file_no, sort_order, created_by, created_at
            FROM automobile_model_image
            WHERE model_id = #{modelId}
            ORDER BY sort_order, id
            """)
    List<AutomobileModelImageRecord> listImages(@Param("modelId") long modelId);

    @Insert("""
            INSERT INTO automobile_model_color(
                model_id, color_name, color_hex, sort_order, status, created_by
            ) VALUES (
                #{modelId}, #{colorName}, #{colorHex}, #{sortOrder}, #{status}, #{createdBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertColor(AutomobileModelColorRecord color);

    @Select("""
            SELECT id, model_id, color_name, color_hex, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_model_color
            WHERE id = #{id} AND model_id = #{modelId}
            """)
    AutomobileModelColorRecord selectColor(
            @Param("id") long id,
            @Param("modelId") long modelId
    );

    @Select("""
            SELECT id, model_id, color_name, color_hex, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_model_color
            WHERE model_id = #{modelId} AND color_name = #{colorName}
            """)
    AutomobileModelColorRecord selectColorByName(
            @Param("modelId") long modelId,
            @Param("colorName") String colorName
    );

    @Select("""
            SELECT id, model_id, color_name, color_hex, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_model_color
            WHERE model_id = #{modelId}
            ORDER BY sort_order, id
            """)
    List<AutomobileModelColorRecord> listColors(@Param("modelId") long modelId);

    @Update("""
            UPDATE automobile_model_color
            SET color_name = #{colorName},
                color_hex = #{colorHex},
                sort_order = #{sortOrder},
                status = #{status},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND model_id = #{modelId}
            """)
    int updateColor(
            @Param("id") long id,
            @Param("modelId") long modelId,
            @Param("colorName") String colorName,
            @Param("colorHex") String colorHex,
            @Param("sortOrder") int sortOrder,
            @Param("status") String status
    );

    @Insert("""
            INSERT INTO automobile_model_version(
                model_id, version_name, version_year, sort_order, status, created_by
            ) VALUES (
                #{modelId}, #{versionName}, #{versionYear}, #{sortOrder}, #{status}, #{createdBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertVersion(AutomobileModelVersionRecord version);

    @Select("""
            SELECT id, model_id, version_name, version_year, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_model_version
            WHERE id = #{id} AND model_id = #{modelId}
            """)
    AutomobileModelVersionRecord selectVersion(
            @Param("id") long id,
            @Param("modelId") long modelId
    );

    @Select("""
            SELECT id, model_id, version_name, version_year, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_model_version
            WHERE model_id = #{modelId} AND version_name = #{versionName}
            """)
    AutomobileModelVersionRecord selectVersionByName(
            @Param("modelId") long modelId,
            @Param("versionName") String versionName
    );

    @Select("""
            SELECT id, model_id, version_name, version_year, sort_order, status,
                   created_by, created_at, updated_at
            FROM automobile_model_version
            WHERE model_id = #{modelId}
            ORDER BY sort_order, id
            """)
    List<AutomobileModelVersionRecord> listVersions(@Param("modelId") long modelId);

    @Update("""
            UPDATE automobile_model_version
            SET version_name = #{versionName},
                version_year = #{versionYear},
                sort_order = #{sortOrder},
                status = #{status},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND model_id = #{modelId}
            """)
    int updateVersion(
            @Param("id") long id,
            @Param("modelId") long modelId,
            @Param("versionName") String versionName,
            @Param("versionYear") Integer versionYear,
            @Param("sortOrder") int sortOrder,
            @Param("status") String status
    );

    @Insert("""
            INSERT INTO automobile_price_source(
                model_id, price_type, amount, source_name, source_reference,
                quoted_at, recorded_by
            ) VALUES (
                #{modelId}, #{priceType}, #{amount}, #{sourceName}, #{sourceReference},
                #{quotedAt}, #{recordedBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertPrice(AutomobilePriceRecord price);

    @Select("""
            SELECT id, model_id, price_type, amount, source_name, source_reference,
                   quoted_at, recorded_by, created_at
            FROM automobile_price_source
            WHERE model_id = #{modelId}
            ORDER BY quoted_at DESC, id DESC
            """)
    List<AutomobilePriceRecord> listPrices(@Param("modelId") long modelId);
}
