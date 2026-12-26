package com.yunshangdongshi.system.domain;

import java.time.LocalDateTime;

public class AnnouncementRecord {
    private Long id;
    private String announcementNo;
    private String title;
    private String summary;
    private String content;
    private String publisherType;
    private String publisherName;
    private String targetScope;
    private Long targetVillageId;
    private String targetVillageName;
    private String status;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime publishedAt;
    private LocalDateTime offShelfAt;
    private Long offShelfByUserId;
    private String offShelfReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAnnouncementNo() { return announcementNo; }
    public void setAnnouncementNo(String announcementNo) { this.announcementNo = announcementNo; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getPublisherType() { return publisherType; }
    public void setPublisherType(String publisherType) { this.publisherType = publisherType; }
    public String getPublisherName() { return publisherName; }
    public void setPublisherName(String publisherName) { this.publisherName = publisherName; }
    public String getTargetScope() { return targetScope; }
    public void setTargetScope(String targetScope) { this.targetScope = targetScope; }
    public Long getTargetVillageId() { return targetVillageId; }
    public void setTargetVillageId(Long targetVillageId) { this.targetVillageId = targetVillageId; }
    public String getTargetVillageName() { return targetVillageName; }
    public void setTargetVillageName(String targetVillageName) { this.targetVillageName = targetVillageName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getOffShelfAt() { return offShelfAt; }
    public void setOffShelfAt(LocalDateTime offShelfAt) { this.offShelfAt = offShelfAt; }
    public Long getOffShelfByUserId() { return offShelfByUserId; }
    public void setOffShelfByUserId(Long offShelfByUserId) { this.offShelfByUserId = offShelfByUserId; }
    public String getOffShelfReason() { return offShelfReason; }
    public void setOffShelfReason(String offShelfReason) { this.offShelfReason = offShelfReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
