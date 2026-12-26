package com.yunshangdongshi.system.domain;

import java.time.LocalDateTime;

public class ShareLinkRecord {
    private Long id;
    private String shareCode;
    private Long sharerUserId;
    private String targetType;
    private Long targetId;
    private String targetNo;
    private String targetName;
    private Long villageId;
    private String source;
    private String status;
    private LocalDateTime disabledAt;
    private Long disabledByUserId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private long visitCount;
    private long attributionCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getShareCode() { return shareCode; }
    public void setShareCode(String shareCode) { this.shareCode = shareCode; }
    public Long getSharerUserId() { return sharerUserId; }
    public void setSharerUserId(Long sharerUserId) { this.sharerUserId = sharerUserId; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public String getTargetNo() { return targetNo; }
    public void setTargetNo(String targetNo) { this.targetNo = targetNo; }
    public String getTargetName() { return targetName; }
    public void setTargetName(String targetName) { this.targetName = targetName; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getDisabledAt() { return disabledAt; }
    public void setDisabledAt(LocalDateTime disabledAt) { this.disabledAt = disabledAt; }
    public Long getDisabledByUserId() { return disabledByUserId; }
    public void setDisabledByUserId(Long disabledByUserId) { this.disabledByUserId = disabledByUserId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public long getVisitCount() { return visitCount; }
    public void setVisitCount(long visitCount) { this.visitCount = visitCount; }
    public long getAttributionCount() { return attributionCount; }
    public void setAttributionCount(long attributionCount) { this.attributionCount = attributionCount; }
}
