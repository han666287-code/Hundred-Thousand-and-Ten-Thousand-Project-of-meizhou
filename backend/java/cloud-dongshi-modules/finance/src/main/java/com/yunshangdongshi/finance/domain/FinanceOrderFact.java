package com.yunshangdongshi.finance.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class FinanceOrderFact {
    private String orderNo;
    private Long villageId;
    private String orderStatus;
    private String paymentStatus;
    private String deliveryStatus;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private BigDecimal goodsAmount;
    private BigDecimal freightAmount;
    private BigDecimal orderPayableAmount;
    private BigDecimal paidAmount;
    private BigDecimal paidWechatAmount;
    private BigDecimal paidVirtualAmount;
    private BigDecimal refundAmount;
    private BigDecimal refundWechatAmount;
    private BigDecimal refundVirtualAmount;
    private String accrualStatus;
    private BigDecimal commissionRate;
    private BigDecimal commissionBase;
    private BigDecimal accruedCommissionAmount;
    private BigDecimal confirmedCommissionAdjustmentAmount;
    private Long pendingCommissionAdjustmentCount;

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public BigDecimal getGoodsAmount() { return goodsAmount; }
    public void setGoodsAmount(BigDecimal goodsAmount) { this.goodsAmount = goodsAmount; }
    public BigDecimal getFreightAmount() { return freightAmount; }
    public void setFreightAmount(BigDecimal freightAmount) { this.freightAmount = freightAmount; }
    public BigDecimal getOrderPayableAmount() { return orderPayableAmount; }
    public void setOrderPayableAmount(BigDecimal orderPayableAmount) {
        this.orderPayableAmount = orderPayableAmount;
    }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }
    public BigDecimal getPaidWechatAmount() { return paidWechatAmount; }
    public void setPaidWechatAmount(BigDecimal paidWechatAmount) {
        this.paidWechatAmount = paidWechatAmount;
    }
    public BigDecimal getPaidVirtualAmount() { return paidVirtualAmount; }
    public void setPaidVirtualAmount(BigDecimal paidVirtualAmount) {
        this.paidVirtualAmount = paidVirtualAmount;
    }
    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }
    public BigDecimal getRefundWechatAmount() { return refundWechatAmount; }
    public void setRefundWechatAmount(BigDecimal refundWechatAmount) {
        this.refundWechatAmount = refundWechatAmount;
    }
    public BigDecimal getRefundVirtualAmount() { return refundVirtualAmount; }
    public void setRefundVirtualAmount(BigDecimal refundVirtualAmount) {
        this.refundVirtualAmount = refundVirtualAmount;
    }
    public String getAccrualStatus() { return accrualStatus; }
    public void setAccrualStatus(String accrualStatus) { this.accrualStatus = accrualStatus; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public void setCommissionRate(BigDecimal commissionRate) {
        this.commissionRate = commissionRate;
    }
    public BigDecimal getCommissionBase() { return commissionBase; }
    public void setCommissionBase(BigDecimal commissionBase) {
        this.commissionBase = commissionBase;
    }
    public BigDecimal getAccruedCommissionAmount() { return accruedCommissionAmount; }
    public void setAccruedCommissionAmount(BigDecimal accruedCommissionAmount) {
        this.accruedCommissionAmount = accruedCommissionAmount;
    }
    public BigDecimal getConfirmedCommissionAdjustmentAmount() {
        return confirmedCommissionAdjustmentAmount;
    }
    public void setConfirmedCommissionAdjustmentAmount(
            BigDecimal confirmedCommissionAdjustmentAmount
    ) {
        this.confirmedCommissionAdjustmentAmount = confirmedCommissionAdjustmentAmount;
    }
    public Long getPendingCommissionAdjustmentCount() {
        return pendingCommissionAdjustmentCount;
    }
    public void setPendingCommissionAdjustmentCount(Long pendingCommissionAdjustmentCount) {
        this.pendingCommissionAdjustmentCount = pendingCommissionAdjustmentCount;
    }
}
