package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WalletLedgerRecord {
    private Long id;
    private String ledgerNo;
    private Long accountId;
    private Long teacherId;
    private Long organizationId;
    private String businessType;
    private String businessNo;
    private String entryType;
    private BigDecimal deltaAvailable;
    private BigDecimal deltaFrozen;
    private BigDecimal availableBefore;
    private BigDecimal availableAfter;
    private BigDecimal frozenBefore;
    private BigDecimal frozenAfter;
    private String reason;
    private Long operatorUserId;
    private LocalDateTime occurredAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getLedgerNo() { return ledgerNo; }
    public void setLedgerNo(String ledgerNo) { this.ledgerNo = ledgerNo; }
    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public String getBusinessType() { return businessType; }
    public void setBusinessType(String businessType) { this.businessType = businessType; }
    public String getBusinessNo() { return businessNo; }
    public void setBusinessNo(String businessNo) { this.businessNo = businessNo; }
    public String getEntryType() { return entryType; }
    public void setEntryType(String entryType) { this.entryType = entryType; }
    public BigDecimal getDeltaAvailable() { return deltaAvailable; }
    public void setDeltaAvailable(BigDecimal deltaAvailable) { this.deltaAvailable = deltaAvailable; }
    public BigDecimal getDeltaFrozen() { return deltaFrozen; }
    public void setDeltaFrozen(BigDecimal deltaFrozen) { this.deltaFrozen = deltaFrozen; }
    public BigDecimal getAvailableBefore() { return availableBefore; }
    public void setAvailableBefore(BigDecimal availableBefore) { this.availableBefore = availableBefore; }
    public BigDecimal getAvailableAfter() { return availableAfter; }
    public void setAvailableAfter(BigDecimal availableAfter) { this.availableAfter = availableAfter; }
    public BigDecimal getFrozenBefore() { return frozenBefore; }
    public void setFrozenBefore(BigDecimal frozenBefore) { this.frozenBefore = frozenBefore; }
    public BigDecimal getFrozenAfter() { return frozenAfter; }
    public void setFrozenAfter(BigDecimal frozenAfter) { this.frozenAfter = frozenAfter; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Long getOperatorUserId() { return operatorUserId; }
    public void setOperatorUserId(Long operatorUserId) { this.operatorUserId = operatorUserId; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
}
