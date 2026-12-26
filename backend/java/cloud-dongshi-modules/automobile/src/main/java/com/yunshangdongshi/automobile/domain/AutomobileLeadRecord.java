package com.yunshangdongshi.automobile.domain;

import java.time.LocalDateTime;

public class AutomobileLeadRecord {
    private Long id;
    private String leadNo;
    private Long userId;
    private String contactName;
    private byte[] mobileEncrypted;
    private String mobileHash;
    private String mobileLast4;
    private Long assignedUserId;
    private Long assignedBy;
    private LocalDateTime assignedAt;
    private LocalDateTime lastFollowUpAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int consultationCount;
    private int testDriveCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getLeadNo() { return leadNo; }
    public void setLeadNo(String leadNo) { this.leadNo = leadNo; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public byte[] getMobileEncrypted() { return mobileEncrypted; }
    public void setMobileEncrypted(byte[] mobileEncrypted) { this.mobileEncrypted = mobileEncrypted; }
    public String getMobileHash() { return mobileHash; }
    public void setMobileHash(String mobileHash) { this.mobileHash = mobileHash; }
    public String getMobileLast4() { return mobileLast4; }
    public void setMobileLast4(String mobileLast4) { this.mobileLast4 = mobileLast4; }
    public Long getAssignedUserId() { return assignedUserId; }
    public void setAssignedUserId(Long assignedUserId) { this.assignedUserId = assignedUserId; }
    public Long getAssignedBy() { return assignedBy; }
    public void setAssignedBy(Long assignedBy) { this.assignedBy = assignedBy; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
    public LocalDateTime getLastFollowUpAt() { return lastFollowUpAt; }
    public void setLastFollowUpAt(LocalDateTime lastFollowUpAt) { this.lastFollowUpAt = lastFollowUpAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public int getConsultationCount() { return consultationCount; }
    public void setConsultationCount(int consultationCount) { this.consultationCount = consultationCount; }
    public int getTestDriveCount() { return testDriveCount; }
    public void setTestDriveCount(int testDriveCount) { this.testDriveCount = testDriveCount; }
}
