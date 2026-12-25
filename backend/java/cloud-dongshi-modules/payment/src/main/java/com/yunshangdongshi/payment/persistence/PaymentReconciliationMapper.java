package com.yunshangdongshi.payment.persistence;

import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface PaymentReconciliationMapper {
    @Select("""
            SELECT
                CURRENT_TIMESTAMP AS generated_at,
                (SELECT COUNT(*) FROM payment_plan) AS payment_plan_total,
                (SELECT COUNT(*) FROM payment_plan WHERE status = 'PAID') AS payment_paid_count,
                (SELECT COALESCE(SUM(wechat_amount), 0)
                   FROM payment_plan WHERE status = 'PAID') AS paid_wechat_amount,
                (SELECT COALESCE(SUM(virtual_currency_amount), 0)
                   FROM payment_plan WHERE status = 'PAID') AS paid_virtual_currency_amount,
                (SELECT COUNT(*) FROM refund_order) AS refund_total_count,
                (SELECT COUNT(*) FROM refund_order WHERE status = 'SUCCESS') AS refund_success_count,
                (SELECT COALESCE(SUM(amount), 0)
                   FROM refund_order WHERE status = 'SUCCESS') AS refund_success_amount,
                (SELECT COUNT(*) FROM refund_order
                   WHERE status IN ('PENDING', 'PROCESSING', 'UNKNOWN', 'FAILED'))
                    AS refund_open_count,
                (SELECT COUNT(*) FROM payment_exception WHERE status = 'OPEN')
                    AS exception_open_count
            """)
    ReconciliationFacts selectFacts();

    class ReconciliationFacts {
        private LocalDateTime generatedAt;
        private long paymentPlanTotal;
        private long paymentPaidCount;
        private BigDecimal paidWechatAmount;
        private BigDecimal paidVirtualCurrencyAmount;
        private long refundTotalCount;
        private long refundSuccessCount;
        private BigDecimal refundSuccessAmount;
        private long refundOpenCount;
        private long exceptionOpenCount;

        public LocalDateTime getGeneratedAt() { return generatedAt; }
        public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
        public long getPaymentPlanTotal() { return paymentPlanTotal; }
        public void setPaymentPlanTotal(long paymentPlanTotal) { this.paymentPlanTotal = paymentPlanTotal; }
        public long getPaymentPaidCount() { return paymentPaidCount; }
        public void setPaymentPaidCount(long paymentPaidCount) { this.paymentPaidCount = paymentPaidCount; }
        public BigDecimal getPaidWechatAmount() { return paidWechatAmount; }
        public void setPaidWechatAmount(BigDecimal paidWechatAmount) { this.paidWechatAmount = paidWechatAmount; }
        public BigDecimal getPaidVirtualCurrencyAmount() { return paidVirtualCurrencyAmount; }
        public void setPaidVirtualCurrencyAmount(BigDecimal paidVirtualCurrencyAmount) { this.paidVirtualCurrencyAmount = paidVirtualCurrencyAmount; }
        public long getRefundTotalCount() { return refundTotalCount; }
        public void setRefundTotalCount(long refundTotalCount) { this.refundTotalCount = refundTotalCount; }
        public long getRefundSuccessCount() { return refundSuccessCount; }
        public void setRefundSuccessCount(long refundSuccessCount) { this.refundSuccessCount = refundSuccessCount; }
        public BigDecimal getRefundSuccessAmount() { return refundSuccessAmount; }
        public void setRefundSuccessAmount(BigDecimal refundSuccessAmount) { this.refundSuccessAmount = refundSuccessAmount; }
        public long getRefundOpenCount() { return refundOpenCount; }
        public void setRefundOpenCount(long refundOpenCount) { this.refundOpenCount = refundOpenCount; }
        public long getExceptionOpenCount() { return exceptionOpenCount; }
        public void setExceptionOpenCount(long exceptionOpenCount) { this.exceptionOpenCount = exceptionOpenCount; }
    }
}
