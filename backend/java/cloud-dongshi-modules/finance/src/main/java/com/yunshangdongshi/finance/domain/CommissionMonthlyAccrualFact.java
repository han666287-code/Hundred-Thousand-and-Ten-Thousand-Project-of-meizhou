package com.yunshangdongshi.finance.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CommissionMonthlyAccrualFact {
    private String accrualNo;
    private String orderNo;
    private Long villageId;
    private String accrualStatus;
    private BigDecimal commissionRate;
    private BigDecimal productWechatAmount;
    private BigDecimal productVirtualAmount;
    private BigDecimal commissionBase;
    private BigDecimal accruedCommissionAmount;
    private String roundingStatus;
    private String settlementStatus;
    private String orderPaymentStatus;
    private LocalDateTime orderPaidAt;
    private BigDecimal confirmedBaseReduction;
    private BigDecimal confirmedAdjustmentAmount;
    private Long pendingAdjustmentCount;

    public String getAccrualNo() { return accrualNo; }
    public void setAccrualNo(String accrualNo) { this.accrualNo = accrualNo; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public String getAccrualStatus() { return accrualStatus; }
    public void setAccrualStatus(String accrualStatus) {
        this.accrualStatus = accrualStatus;
    }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public void setCommissionRate(BigDecimal commissionRate) {
        this.commissionRate = commissionRate;
    }
    public BigDecimal getProductWechatAmount() { return productWechatAmount; }
    public void setProductWechatAmount(BigDecimal productWechatAmount) {
        this.productWechatAmount = productWechatAmount;
    }
    public BigDecimal getProductVirtualAmount() { return productVirtualAmount; }
    public void setProductVirtualAmount(BigDecimal productVirtualAmount) {
        this.productVirtualAmount = productVirtualAmount;
    }
    public BigDecimal getCommissionBase() { return commissionBase; }
    public void setCommissionBase(BigDecimal commissionBase) {
        this.commissionBase = commissionBase;
    }
    public BigDecimal getAccruedCommissionAmount() {
        return accruedCommissionAmount;
    }
    public void setAccruedCommissionAmount(BigDecimal accruedCommissionAmount) {
        this.accruedCommissionAmount = accruedCommissionAmount;
    }
    public String getRoundingStatus() { return roundingStatus; }
    public void setRoundingStatus(String roundingStatus) {
        this.roundingStatus = roundingStatus;
    }
    public String getSettlementStatus() { return settlementStatus; }
    public void setSettlementStatus(String settlementStatus) {
        this.settlementStatus = settlementStatus;
    }
    public String getOrderPaymentStatus() { return orderPaymentStatus; }
    public void setOrderPaymentStatus(String orderPaymentStatus) {
        this.orderPaymentStatus = orderPaymentStatus;
    }
    public LocalDateTime getOrderPaidAt() { return orderPaidAt; }
    public void setOrderPaidAt(LocalDateTime orderPaidAt) {
        this.orderPaidAt = orderPaidAt;
    }
    public BigDecimal getConfirmedBaseReduction() {
        return confirmedBaseReduction;
    }
    public void setConfirmedBaseReduction(BigDecimal confirmedBaseReduction) {
        this.confirmedBaseReduction = confirmedBaseReduction;
    }
    public BigDecimal getConfirmedAdjustmentAmount() {
        return confirmedAdjustmentAmount;
    }
    public void setConfirmedAdjustmentAmount(BigDecimal value) {
        this.confirmedAdjustmentAmount = value;
    }
    public Long getPendingAdjustmentCount() { return pendingAdjustmentCount; }
    public void setPendingAdjustmentCount(Long pendingAdjustmentCount) {
        this.pendingAdjustmentCount = pendingAdjustmentCount;
    }
}
