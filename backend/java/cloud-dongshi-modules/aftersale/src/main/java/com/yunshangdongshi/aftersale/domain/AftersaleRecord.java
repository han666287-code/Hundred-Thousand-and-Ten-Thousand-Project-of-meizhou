package com.yunshangdongshi.aftersale.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AftersaleRecord {
    private Long id;
    private String aftersaleNo;
    private String orderNo;
    private Long orderItemId;
    private Long villageId;
    private Long userId;
    private String aftersaleType;
    private String reason;
    private String status;
    private Boolean userConfirmed;
    private String problemLevel;
    private String resolutionType;
    private String resolutionSummary;
    private BigDecimal compensationAmount;
    private String compensationBasis;
    private String negotiatedResult;
    private Long operatorUserId;
    private LocalDateTime completedAt;
    private LocalDateTime confirmedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAftersaleNo() { return aftersaleNo; }
    public void setAftersaleNo(String aftersaleNo) { this.aftersaleNo = aftersaleNo; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getAftersaleType() { return aftersaleType; }
    public void setAftersaleType(String aftersaleType) { this.aftersaleType = aftersaleType; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Boolean getUserConfirmed() { return userConfirmed; }
    public void setUserConfirmed(Boolean userConfirmed) { this.userConfirmed = userConfirmed; }
    public String getProblemLevel() { return problemLevel; }
    public void setProblemLevel(String problemLevel) { this.problemLevel = problemLevel; }
    public String getResolutionType() { return resolutionType; }
    public void setResolutionType(String resolutionType) { this.resolutionType = resolutionType; }
    public String getResolutionSummary() { return resolutionSummary; }
    public void setResolutionSummary(String resolutionSummary) { this.resolutionSummary = resolutionSummary; }
    public BigDecimal getCompensationAmount() { return compensationAmount; }
    public void setCompensationAmount(BigDecimal compensationAmount) { this.compensationAmount = compensationAmount; }
    public String getCompensationBasis() { return compensationBasis; }
    public void setCompensationBasis(String compensationBasis) { this.compensationBasis = compensationBasis; }
    public String getNegotiatedResult() { return negotiatedResult; }
    public void setNegotiatedResult(String negotiatedResult) { this.negotiatedResult = negotiatedResult; }
    public Long getOperatorUserId() { return operatorUserId; }
    public void setOperatorUserId(Long operatorUserId) { this.operatorUserId = operatorUserId; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }
}
