package com.yunshangdongshi.aftersale.persistence;

import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface AftersaleMapper {
    @Insert("""
            INSERT INTO aftersale_case(
                aftersale_no, order_no, order_item_id, village_id, user_id,
                aftersale_type, reason, status
            ) VALUES (
                #{aftersaleNo}, #{orderNo}, #{orderItemId}, #{villageId}, #{userId},
                #{aftersaleType}, #{reason}, 'PENDING'
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AftersaleRecord record);

    @Select("""
            SELECT id, aftersale_no, order_no, order_item_id, village_id, user_id,
                   aftersale_type, reason, status, user_confirmed, problem_level,
                   resolution_type, resolution_summary, compensation_amount,
                   compensation_basis, negotiated_result, operator_user_id,
                   completed_at, confirmed_at, evidence_exempt, evidence_exempt_reason,
                   duplicate_risk_status, duplicate_risk_reason, revoked_at,
                   dispute_status, dispute_reason, disputed_at
            FROM aftersale_case WHERE aftersale_no = #{no}
            """)
    AftersaleRecord select(@Param("no") String aftersaleNo);

    @Select("""
            SELECT id, aftersale_no, order_no, order_item_id, village_id, user_id,
                   aftersale_type, reason, status, user_confirmed, problem_level,
                   resolution_type, resolution_summary, compensation_amount,
                   compensation_basis, negotiated_result, operator_user_id,
                   completed_at, confirmed_at, evidence_exempt, evidence_exempt_reason,
                   duplicate_risk_status, duplicate_risk_reason, revoked_at,
                   dispute_status, dispute_reason, disputed_at
            FROM aftersale_case
            WHERE village_id = #{villageId}
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<AftersaleRecord> listByVillage(
            @Param("villageId") long villageId,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Select("""
            SELECT id, aftersale_no, order_no, order_item_id, village_id, user_id,
                   aftersale_type, reason, status, user_confirmed, problem_level,
                   resolution_type, resolution_summary, compensation_amount,
                   compensation_basis, negotiated_result, operator_user_id,
                   completed_at, confirmed_at, evidence_exempt, evidence_exempt_reason,
                   duplicate_risk_status, duplicate_risk_reason, revoked_at,
                   dispute_status, dispute_reason, disputed_at
            FROM aftersale_case
            WHERE user_id = #{userId}
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<AftersaleRecord> listByUser(@Param("userId") long userId, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM aftersale_case WHERE order_item_id = #{orderItemId} AND status = 'PENDING'")
    int countPendingByOrderItem(@Param("orderItemId") long orderItemId);

    @Update("UPDATE aftersale_case SET status = #{status} WHERE aftersale_no = #{no} AND status <> #{status}")
    int updateStatus(@Param("no") String no, @Param("status") String status);

    @Select("""
            SELECT COUNT(*) FROM aftersale_case
            WHERE order_item_id = #{orderItemId}
              AND aftersale_type = 'COMPENSATION'
              AND status = 'COMPLETED'
            """)
    int countCompletedCompensationByOrderItem(@Param("orderItemId") long orderItemId);

    @Update("""
            UPDATE aftersale_case
            SET status = 'WAITING_SUPPLEMENT'
            WHERE aftersale_no = #{no} AND status = 'PENDING'
            """)
    int requestSupplement(@Param("no") String no);

    @Update("""
            UPDATE aftersale_case
            SET status = 'PENDING'
            WHERE aftersale_no = #{no} AND status = 'WAITING_SUPPLEMENT'
            """)
    int submitSupplement(@Param("no") String no);

    @Update("""
            UPDATE aftersale_case
            SET status = 'REVOKED', revoked_at = CURRENT_TIMESTAMP
            WHERE aftersale_no = #{no}
              AND user_id = #{userId}
              AND status IN ('PENDING', 'WAITING_SUPPLEMENT')
            """)
    int withdraw(@Param("no") String no, @Param("userId") long userId);

    @Update("""
            UPDATE aftersale_case
            SET evidence_exempt = 1, evidence_exempt_reason = #{reason}
            WHERE aftersale_no = #{no} AND status = 'PENDING'
            """)
    int waiveEvidence(@Param("no") String no, @Param("reason") String reason);

    @Update("""
            UPDATE aftersale_case
            SET duplicate_risk_status = 'SUSPECTED',
                duplicate_risk_reason = #{reason}
            WHERE aftersale_no = #{no}
              AND status NOT IN ('REVOKED', 'REJECTED')
            """)
    int markDuplicateRisk(@Param("no") String no, @Param("reason") String reason);

    @Update("""
            UPDATE aftersale_case
            SET duplicate_risk_status = #{riskStatus},
                status = #{status},
                duplicate_risk_reason = #{reason}
            WHERE aftersale_no = #{no}
              AND duplicate_risk_status = 'SUSPECTED'
              AND status = #{expectedStatus}
            """)
    int reviewDuplicateRisk(
            @Param("no") String no,
            @Param("riskStatus") String riskStatus,
            @Param("status") String status,
            @Param("reason") String reason,
            @Param("expectedStatus") String expectedStatus
    );

    @Update("""
            UPDATE aftersale_case
            SET dispute_status = 'OPEN',
                dispute_reason = #{reason},
                disputed_at = CURRENT_TIMESTAMP,
                user_confirmed = 0
            WHERE aftersale_no = #{no}
              AND user_id = #{userId}
              AND status = 'COMPLETED'
              AND dispute_status = 'NONE'
              AND (user_confirmed IS NULL OR user_confirmed = 0)
            """)
    int openDispute(
            @Param("no") String no,
            @Param("userId") long userId,
            @Param("reason") String reason
    );

    @Update("""
            UPDATE aftersale_case
            SET status = 'COMPLETED',
                resolution_type = #{resolutionType},
                resolution_summary = #{resolutionSummary},
                compensation_amount = #{compensationAmount},
                compensation_basis = #{compensationBasis},
                negotiated_result = #{negotiatedResult},
                problem_level = #{problemLevel},
                operator_user_id = #{operatorUserId},
                completed_at = CURRENT_TIMESTAMP
            WHERE aftersale_no = #{aftersaleNo} AND status = 'PENDING'
            """)
    int complete(
            @Param("aftersaleNo") String aftersaleNo,
            @Param("resolutionType") String resolutionType,
            @Param("resolutionSummary") String resolutionSummary,
            @Param("compensationAmount") BigDecimal compensationAmount,
            @Param("compensationBasis") String compensationBasis,
            @Param("negotiatedResult") String negotiatedResult,
            @Param("problemLevel") String problemLevel,
            @Param("operatorUserId") long operatorUserId
    );

    @Update("""
            UPDATE aftersale_case
            SET user_confirmed = 1, confirmed_at = CURRENT_TIMESTAMP
            WHERE aftersale_no = #{aftersaleNo}
              AND user_id = #{userId}
              AND status = 'COMPLETED'
              AND (user_confirmed IS NULL OR user_confirmed = 0)
            """)
    int confirm(@Param("aftersaleNo") String aftersaleNo, @Param("userId") long userId);

    @Insert("""
            INSERT INTO aftersale_outbound(
                outbound_no, aftersale_no, order_no, village_id, product_id,
                outbound_type, quantity, operator_user_id, remark
            ) VALUES (
                #{outboundNo}, #{aftersaleNo}, #{orderNo}, #{villageId}, #{productId},
                #{outboundType}, #{quantity}, #{operatorUserId}, #{remark}
            )
            """)
    int insertOutbound(
            @Param("outboundNo") String outboundNo,
            @Param("aftersaleNo") String aftersaleNo,
            @Param("orderNo") String orderNo,
            @Param("villageId") long villageId,
            @Param("productId") long productId,
            @Param("outboundType") String outboundType,
            @Param("quantity") int quantity,
            @Param("operatorUserId") long operatorUserId,
            @Param("remark") String remark
    );

    @Select("""
            SELECT outbound_no, aftersale_no, order_no, village_id, product_id,
                   outbound_type, quantity, operator_user_id, remark, created_at
            FROM aftersale_outbound
            WHERE aftersale_no = #{aftersaleNo} AND outbound_type = #{outboundType}
            """)
    OutboundRecord selectOutbound(
            @Param("aftersaleNo") String aftersaleNo,
            @Param("outboundType") String outboundType
    );

    class OutboundRecord {
        private Long id;
        private String outboundNo;
        private String aftersaleNo;
        private String orderNo;
        private Long villageId;
        private Long productId;
        private String outboundType;
        private int quantity;
        private Long operatorUserId;
        private String remark;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getOutboundNo() { return outboundNo; }
        public void setOutboundNo(String outboundNo) { this.outboundNo = outboundNo; }
        public String getAftersaleNo() { return aftersaleNo; }
        public void setAftersaleNo(String aftersaleNo) { this.aftersaleNo = aftersaleNo; }
        public String getOrderNo() { return orderNo; }
        public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
        public Long getVillageId() { return villageId; }
        public void setVillageId(Long villageId) { this.villageId = villageId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getOutboundType() { return outboundType; }
        public void setOutboundType(String outboundType) { this.outboundType = outboundType; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public Long getOperatorUserId() { return operatorUserId; }
        public void setOperatorUserId(Long operatorUserId) { this.operatorUserId = operatorUserId; }
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
