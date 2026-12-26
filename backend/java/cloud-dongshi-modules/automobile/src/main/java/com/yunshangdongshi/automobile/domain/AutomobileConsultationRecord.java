package com.yunshangdongshi.automobile.domain;

import java.time.LocalDateTime;

public class AutomobileConsultationRecord {
    private Long id;
    private String consultationNo;
    private Long leadId;
    private Long userId;
    private Long modelId;
    private String modelNameSnapshot;
    private String brandNameSnapshot;
    private String contactName;
    private byte[] mobileEncrypted;
    private String mobileHash;
    private String mobileLast4;
    private String content;
    private LocalDateTime createdAt;
    private String leadNo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConsultationNo() { return consultationNo; }
    public void setConsultationNo(String consultationNo) { this.consultationNo = consultationNo; }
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
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getLeadNo() { return leadNo; }
    public void setLeadNo(String leadNo) { this.leadNo = leadNo; }
}
