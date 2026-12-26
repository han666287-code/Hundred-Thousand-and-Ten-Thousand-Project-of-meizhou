package com.yunshangdongshi.tourism.domain;

import java.time.LocalDateTime;

public class GovernmentServiceColumnRecord {
    private Long id;
    private String columnNo;
    private String title;
    private String summary;
    private String accessType;
    private String information;
    private String externalUrl;
    private String jumpNotice;
    private String sourceName;
    private String responsibleSubject;
    private String status;
    private int sortOrder;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getColumnNo() { return columnNo; }
    public void setColumnNo(String columnNo) { this.columnNo = columnNo; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getAccessType() { return accessType; }
    public void setAccessType(String accessType) { this.accessType = accessType; }
    public String getInformation() { return information; }
    public void setInformation(String information) { this.information = information; }
    public String getExternalUrl() { return externalUrl; }
    public void setExternalUrl(String externalUrl) { this.externalUrl = externalUrl; }
    public String getJumpNotice() { return jumpNotice; }
    public void setJumpNotice(String jumpNotice) { this.jumpNotice = jumpNotice; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public String getResponsibleSubject() { return responsibleSubject; }
    public void setResponsibleSubject(String responsibleSubject) { this.responsibleSubject = responsibleSubject; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
