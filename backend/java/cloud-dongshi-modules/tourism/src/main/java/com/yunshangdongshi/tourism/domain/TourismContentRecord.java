package com.yunshangdongshi.tourism.domain;

import java.time.LocalDateTime;

public class TourismContentRecord {
    private Long id;
    private String contentNo;
    private String scopeType;
    private Long villageId;
    private String villageName;
    private Long organizationId;
    private String villageStatus;
    private Long categoryId;
    private String categoryCode;
    private String categoryName;
    private String status;
    private Long currentRevisionId;
    private Long publishedRevisionId;
    private Integer currentRevisionNo;
    private String currentTitle;
    private String currentSummary;
    private String currentCoverFileNo;
    private String currentSourceName;
    private LocalDateTime currentValidFrom;
    private LocalDateTime currentValidUntil;
    private LocalDateTime currentPublishedAt;
    private String currentReviewStatus;
    private Long createdBy;
    private LocalDateTime publishedAt;
    private LocalDateTime offShelfAt;
    private Long offShelfByUserId;
    private String offShelfSource;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getContentNo() { return contentNo; }
    public void setContentNo(String contentNo) { this.contentNo = contentNo; }
    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public String getVillageName() { return villageName; }
    public void setVillageName(String villageName) { this.villageName = villageName; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public String getVillageStatus() { return villageStatus; }
    public void setVillageStatus(String villageStatus) { this.villageStatus = villageStatus; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getCurrentRevisionId() { return currentRevisionId; }
    public void setCurrentRevisionId(Long currentRevisionId) { this.currentRevisionId = currentRevisionId; }
    public Long getPublishedRevisionId() { return publishedRevisionId; }
    public void setPublishedRevisionId(Long publishedRevisionId) { this.publishedRevisionId = publishedRevisionId; }
    public Integer getCurrentRevisionNo() { return currentRevisionNo; }
    public void setCurrentRevisionNo(Integer currentRevisionNo) { this.currentRevisionNo = currentRevisionNo; }
    public String getCurrentTitle() { return currentTitle; }
    public void setCurrentTitle(String currentTitle) { this.currentTitle = currentTitle; }
    public String getCurrentSummary() { return currentSummary; }
    public void setCurrentSummary(String currentSummary) { this.currentSummary = currentSummary; }
    public String getCurrentCoverFileNo() { return currentCoverFileNo; }
    public void setCurrentCoverFileNo(String currentCoverFileNo) { this.currentCoverFileNo = currentCoverFileNo; }
    public String getCurrentSourceName() { return currentSourceName; }
    public void setCurrentSourceName(String currentSourceName) { this.currentSourceName = currentSourceName; }
    public LocalDateTime getCurrentValidFrom() { return currentValidFrom; }
    public void setCurrentValidFrom(LocalDateTime currentValidFrom) { this.currentValidFrom = currentValidFrom; }
    public LocalDateTime getCurrentValidUntil() { return currentValidUntil; }
    public void setCurrentValidUntil(LocalDateTime currentValidUntil) { this.currentValidUntil = currentValidUntil; }
    public LocalDateTime getCurrentPublishedAt() { return currentPublishedAt; }
    public void setCurrentPublishedAt(LocalDateTime currentPublishedAt) { this.currentPublishedAt = currentPublishedAt; }
    public String getCurrentReviewStatus() { return currentReviewStatus; }
    public void setCurrentReviewStatus(String currentReviewStatus) { this.currentReviewStatus = currentReviewStatus; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getOffShelfAt() { return offShelfAt; }
    public void setOffShelfAt(LocalDateTime offShelfAt) { this.offShelfAt = offShelfAt; }
    public Long getOffShelfByUserId() { return offShelfByUserId; }
    public void setOffShelfByUserId(Long offShelfByUserId) { this.offShelfByUserId = offShelfByUserId; }
    public String getOffShelfSource() { return offShelfSource; }
    public void setOffShelfSource(String offShelfSource) { this.offShelfSource = offShelfSource; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
