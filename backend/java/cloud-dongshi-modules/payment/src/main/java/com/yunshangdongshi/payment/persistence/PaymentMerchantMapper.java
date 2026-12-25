package com.yunshangdongshi.payment.persistence;

import com.yunshangdongshi.payment.domain.PaymentMerchantRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

public interface PaymentMerchantMapper {
    @Insert("""
            INSERT INTO payment_merchant_config(
                merchant_config_no, channel, provider_mode,
                service_provider_id, merchant_id, sub_merchant_id, app_id,
                legal_entity_name, scope_type, scope_id,
                credential_ref, credential_version, status,
                effective_from, effective_to, version, created_by
            ) VALUES (
                #{configNo}, #{channel}, #{providerMode},
                #{serviceProviderId}, #{merchantId}, #{subMerchantId}, #{appId},
                #{legalEntityName}, #{scopeType}, #{scopeId},
                #{credentialRef}, #{credentialVersion}, 'DRAFT',
                #{effectiveFrom}, #{effectiveTo}, #{version}, #{createdBy}
            )
            """)
    int insert(
            @Param("configNo") String configNo,
            @Param("channel") String channel,
            @Param("providerMode") String providerMode,
            @Param("serviceProviderId") String serviceProviderId,
            @Param("merchantId") String merchantId,
            @Param("subMerchantId") String subMerchantId,
            @Param("appId") String appId,
            @Param("legalEntityName") String legalEntityName,
            @Param("scopeType") String scopeType,
            @Param("scopeId") long scopeId,
            @Param("credentialRef") String credentialRef,
            @Param("credentialVersion") String credentialVersion,
            @Param("effectiveFrom") LocalDateTime effectiveFrom,
            @Param("effectiveTo") LocalDateTime effectiveTo,
            @Param("version") int version,
            @Param("createdBy") long createdBy
    );

    @Select("""
            SELECT COALESCE(MAX(version), 0)
            FROM payment_merchant_config
            WHERE channel = #{channel}
              AND scope_type = #{scopeType}
              AND scope_id = #{scopeId}
            """)
    int selectMaxVersion(
            @Param("channel") String channel,
            @Param("scopeType") String scopeType,
            @Param("scopeId") long scopeId
    );

    @Select("""
            SELECT id, merchant_config_no, channel, provider_mode,
                   service_provider_id, merchant_id, sub_merchant_id, app_id,
                   legal_entity_name, scope_type, scope_id,
                   credential_ref, credential_version, status,
                   effective_from, effective_to, version, created_by,
                   created_at, updated_at
            FROM payment_merchant_config
            WHERE merchant_config_no = #{configNo}
            """)
    PaymentMerchantRecord selectByConfigNo(@Param("configNo") String configNo);

    @Select("""
            SELECT id, merchant_config_no, channel, provider_mode,
                   service_provider_id, merchant_id, sub_merchant_id, app_id,
                   legal_entity_name, scope_type, scope_id,
                   credential_ref, credential_version, status,
                   effective_from, effective_to, version, created_by,
                   created_at, updated_at
            FROM payment_merchant_config
            WHERE channel = 'WECHAT'
              AND scope_type = 'VILLAGE'
              AND scope_id = #{villageId}
              AND status = 'ACTIVE'
              AND effective_from <= CURRENT_TIMESTAMP(3)
              AND (effective_to IS NULL OR effective_to > CURRENT_TIMESTAMP(3))
            ORDER BY version DESC
            LIMIT 1
            """)
    PaymentMerchantRecord selectActiveVillageConfig(@Param("villageId") long villageId);

    @Select("""
            SELECT id, merchant_config_no, channel, provider_mode,
                   service_provider_id, merchant_id, sub_merchant_id, app_id,
                   legal_entity_name, scope_type, scope_id,
                   credential_ref, credential_version, status,
                   effective_from, effective_to, version, created_by,
                   created_at, updated_at
            FROM payment_merchant_config
            WHERE (#{villageId} IS NULL OR scope_id = #{villageId})
            ORDER BY scope_id, version DESC
            """)
    List<PaymentMerchantRecord> list(@Param("villageId") Long villageId);
}
