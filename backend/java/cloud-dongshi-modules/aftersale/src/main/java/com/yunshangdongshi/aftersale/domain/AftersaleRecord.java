package com.yunshangdongshi.aftersale.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
    private boolean evidenceExempt;
    private String evidenceExemptReason;
    private String duplicateRiskStatus;
    private String duplicateRiskReason;
    private LocalDateTime revokedAt;
    private String disputeStatus;
    private String disputeReason;
    private LocalDateTime disputedAt;
    private List<AftersaleEvidenceRecord> evidence = new ArrayList<>();
    private List<AftersaleActionRecord> actions = new ArrayList<>();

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
    public boolean isEvidenceExempt() { return evidenceExempt; }
    public void setEvidenceExempt(boolean evidenceExempt) { this.evidenceExempt = evidenceExempt; }
    public String getEvidenceExemptReason() { return evidenceExemptReason; }
    public void setEvidenceExemptReason(String evidenceExemptReason) { this.evidenceExemptReason = evidenceExemptReason; }
    public String getDuplicateRiskStatus() { return duplicateRiskStatus; }
    public void setDuplicateRiskStatus(String duplicateRiskStatus) { this.duplicateRiskStatus = duplicateRiskStatus; }
    public String getDuplicateRiskReason() { return duplicateRiskReason; }
    public void setDuplicateRiskReason(String duplicateRiskReason) { this.duplicateRiskReason = duplicateRiskReason; }
    public LocalDateTime getRevokedAt() { return revokedAt; }
    public void setRevokedAt(LocalDateTime revokedAt) { this.revokedAt = revokedAt; }
    public String getDisputeStatus() { return disputeStatus; }
    public void setDisputeStatus(String disputeStatus) { this.disputeStatus = disputeStatus; }
    public String getDisputeReason() { return disputeReason; }
    public void setDisputeReason(String disputeReason) { this.disputeReason = disputeReason; }
    public LocalDateTime getDisputedAt() { return disputedAt; }
    public void setDisputedAt(LocalDateTime disputedAt) { this.disputedAt = disputedAt; }
    public List<AftersaleEvidenceRecord> getEvidence() { return evidence; }
    public void setEvidence(List<AftersaleEvidenceRecord> evidence) {
        this.evidence = evidence == null ? new ArrayList<>() : evidence;
    }
    public List<AftersaleActionRecord> getActions() { return actions; }
    public void setActions(List<AftersaleActionRecord> actions) {
        this.actions = actions == null ? new ArrayList<>() : actions;
    }
}
