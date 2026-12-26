package com.yunshangdongshi.automobile.domain;

import java.time.LocalDateTime;

public class AutomobileCampaignRegistrationRecord {
    private Long id;
    private String registrationNo;
    private Long campaignId;
    private String campaignNo;
    private Long campaignVersionId;
    private int campaignVersionNo;
    private Long userId;
    private Long modelId;
    private String campaignTitleSnapshot;
    private String modelNameSnapshot;
    private String contactName;
    private byte[] mobileEncrypted;
    private String mobileHash;
    private String mobileLast4;
    private String ruleSnapshotJson;
    private String registrationDataJson;
    private String status;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRegistrationNo() { return registrationNo; }
    public void setRegistrationNo(String registrationNo) { this.registrationNo = registrationNo; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public String getCampaignNo() { return campaignNo; }
    public void setCampaignNo(String campaignNo) { this.campaignNo = campaignNo; }
    public Long getCampaignVersionId() { return campaignVersionId; }
    public void setCampaignVersionId(Long campaignVersionId) { this.campaignVersionId = campaignVersionId; }
    public int getCampaignVersionNo() { return campaignVersionNo; }
    public void setCampaignVersionNo(int campaignVersionNo) { this.campaignVersionNo = campaignVersionNo; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getModelId() { return modelId; }
    public void setModelId(Long modelId) { this.modelId = modelId; }
    public String getCampaignTitleSnapshot() { return campaignTitleSnapshot; }
    public void setCampaignTitleSnapshot(String campaignTitleSnapshot) { this.campaignTitleSnapshot = campaignTitleSnapshot; }
    public String getModelNameSnapshot() { return modelNameSnapshot; }
    public void setModelNameSnapshot(String modelNameSnapshot) { this.modelNameSnapshot = modelNameSnapshot; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public byte[] getMobileEncrypted() { return mobileEncrypted; }
    public void setMobileEncrypted(byte[] mobileEncrypted) { this.mobileEncrypted = mobileEncrypted; }
    public String getMobileHash() { return mobileHash; }
    public void setMobileHash(String mobileHash) { this.mobileHash = mobileHash; }
    public String getMobileLast4() { return mobileLast4; }
    public void setMobileLast4(String mobileLast4) { this.mobileLast4 = mobileLast4; }
    public String getRuleSnapshotJson() { return ruleSnapshotJson; }
    public void setRuleSnapshotJson(String ruleSnapshotJson) { this.ruleSnapshotJson = ruleSnapshotJson; }
    public String getRegistrationDataJson() { return registrationDataJson; }
    public void setRegistrationDataJson(String registrationDataJson) { this.registrationDataJson = registrationDataJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
