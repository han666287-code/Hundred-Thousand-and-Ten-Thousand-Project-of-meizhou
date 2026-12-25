package com.yunshangdongshi.finance.persistence;

import com.yunshangdongshi.finance.domain.CommissionAccrualRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

public interface CommissionAccrualMapper {
    @Insert("""
            INSERT INTO commission_accrual(
                accrual_no, order_no, village_id, rule_version_id, commission_rate,
                product_wechat_amount, product_virtual_amount, commission_base,
                accrued_amount, status, rounding_status, settlement_status
            ) VALUES (
                #{accrualNo}, #{orderNo}, #{villageId}, #{ruleVersionId}, #{commissionRate},
                #{productWechatAmount}, #{productVirtualAmount}, #{commissionBase},
                #{accruedAmount}, #{status}, 'UNROUNDED', 'NOT_SETTLED'
            )
            """)
    int insert(
            @Param("accrualNo") String accrualNo,
            @Param("orderNo") String orderNo,
            @Param("villageId") long villageId,
            @Param("ruleVersionId") Long ruleVersionId,
            @Param("commissionRate") BigDecimal commissionRate,
            @Param("productWechatAmount") BigDecimal productWechatAmount,
            @Param("productVirtualAmount") BigDecimal productVirtualAmount,
            @Param("commissionBase") BigDecimal commissionBase,
            @Param("accruedAmount") BigDecimal accruedAmount,
            @Param("status") String status
    );

    @Select("""
            SELECT id, accrual_no, order_no, village_id, rule_version_id,
                   commission_rate, product_wechat_amount, product_virtual_amount,
                   commission_base, accrued_amount, status, rounding_status,
                   settlement_status, created_at
            FROM commission_accrual
            WHERE order_no = #{orderNo}
            """)
    CommissionAccrualRecord selectByOrderNo(@Param("orderNo") String orderNo);

    @Select("""
            SELECT id, accrual_no, order_no, village_id, rule_version_id,
                   commission_rate, product_wechat_amount, product_virtual_amount,
                   commission_base, accrued_amount, status, rounding_status,
                   settlement_status, created_at
            FROM commission_accrual
            WHERE id = #{id}
            """)
    CommissionAccrualRecord selectById(@Param("id") long id);

    @Select("""
            SELECT id, accrual_no, order_no, village_id, rule_version_id,
                   commission_rate, product_wechat_amount, product_virtual_amount,
                   commission_base, accrued_amount, status, rounding_status,
                   settlement_status, created_at
            FROM commission_accrual
            WHERE id = #{id}
            FOR UPDATE
            """)
    CommissionAccrualRecord selectByIdForUpdate(@Param("id") long id);
}
