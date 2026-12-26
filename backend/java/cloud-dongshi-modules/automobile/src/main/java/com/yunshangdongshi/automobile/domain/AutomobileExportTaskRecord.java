package com.yunshangdongshi.automobile.domain;

import java.time.LocalDateTime;

public class AutomobileExportTaskRecord {
    private Long id;
    private String exportNo;
    private String reportType;
    private Long operatorUserId;
    private LocalDateTime fromInclusive;
    private LocalDateTime toExclusive;
    private Long modelId;
    private String metricVersion;
    private String querySummary;
    private int rowCount;
    private String fileName;
    private String contentType;
    private long fileSize;
    private String fileSha256;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getExportNo() { return exportNo; }
    public void setExportNo(String exportNo) { this.exportNo = exportNo; }
    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
    public Long getOperatorUserId() { return operatorUserId; }
    public void setOperatorUserId(Long operatorUserId) { this.operatorUserId = operatorUserId; }
    public LocalDateTime getFromInclusive() { return fromInclusive; }
    public void setFromInclusive(LocalDateTime fromInclusive) { this.fromInclusive = fromInclusive; }
    public LocalDateTime getToExclusive() { return toExclusive; }
    public void setToExclusive(LocalDateTime toExclusive) { this.toExclusive = toExclusive; }
    public Long getModelId() { return modelId; }
    public void setModelId(Long modelId) { this.modelId = modelId; }
    public String getMetricVersion() { return metricVersion; }
    public void setMetricVersion(String metricVersion) { this.metricVersion = metricVersion; }
    public String getQuerySummary() { return querySummary; }
    public void setQuerySummary(String querySummary) { this.querySummary = querySummary; }
    public int getRowCount() { return rowCount; }
    public void setRowCount(int rowCount) { this.rowCount = rowCount; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public String getFileSha256() { return fileSha256; }
    public void setFileSha256(String fileSha256) { this.fileSha256 = fileSha256; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
