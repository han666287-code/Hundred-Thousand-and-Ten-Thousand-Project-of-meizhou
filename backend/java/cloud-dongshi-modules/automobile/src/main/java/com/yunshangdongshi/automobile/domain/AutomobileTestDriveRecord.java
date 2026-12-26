package com.yunshangdongshi.automobile.domain;

import java.time.LocalDateTime;

public class AutomobileTestDriveRecord {
    private Long id;
    private String testDriveNo;
    private Long leadId;
    private Long userId;
    private Long modelId;
    private String modelNameSnapshot;
    private String brandNameSnapshot;
    private String contactName;
    private byte[] mobileEncrypted;
    private String mobileHash;
    private String mobileLast4;
    private String preferredTimeSlot;
    private String note;
    private String status;
    private LocalDateTime createdAt;
    private String leadNo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTestDriveNo() { return testDriveNo; }
    public void setTestDriveNo(String testDriveNo) { this.testDriveNo = testDriveNo; }
    public Long getLeadId() { return leadId; }
    public void setLeadId(Long leadId) { this.leadId = leadId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getModelId() { return modelId; }
    public void setModelId(Long modelId) { this.modelId = modelId; }
    public String getModelNameSnapshot() { return modelNameSnapshot; }
    public void setModelNameSnapshot(String modelNameSnapshot) { this.modelNameSnapshot = modelNameSnapshot; }
    public String getBrandNameSnapshot() { return brandNameSnapshot; }
    public void setBrandNameSnapshot(String brandNameSnapshot) { this.brandNameSnapshot = brandNameSnapshot; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public byte[] getMobileEncrypted() { return mobileEncrypted; }
    public void setMobileEncrypted(byte[] mobileEncrypted) { this.mobileEncrypted = mobileEncrypted; }
    public String getMobileHash() { return mobileHash; }
    public void setMobileHash(String mobileHash) { this.mobileHash = mobileHash; }
    public String getMobileLast4() { return mobileLast4; }
    public void setMobileLast4(String mobileLast4) { this.mobileLast4 = mobileLast4; }
    public String getPreferredTimeSlot() { return preferredTimeSlot; }
    public void setPreferredTimeSlot(String preferredTimeSlot) { this.preferredTimeSlot = preferredTimeSlot; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getLeadNo() { return leadNo; }
    public void setLeadNo(String leadNo) { this.leadNo = leadNo; }
}
