package com.yunshangdongshi.system.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class AnalyticsProjectionRecord {
    private Long id;
    private String metricCode;
    private String metricVersion;
    private String domainCode;
    private String scopeType;
    private Long scopeId;
    private LocalDate businessDate;
    private BigDecimal metricValue;
    private Long sampleCount;
    private Long sourceMaxId;
    private String sourceDigest;
    private Long rebuiltBy;
    private LocalDateTime rebuiltAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }
    public String getMetricVersion() { return metricVersion; }
    public void setMetricVersion(String metricVersion) { this.metricVersion = metricVersion; }
    public String getDomainCode() { return domainCode; }
    public void setDomainCode(String domainCode) { this.domainCode = domainCode; }
    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }
    public Long getScopeId() { return scopeId; }
    public void setScopeId(Long scopeId) { this.scopeId = scopeId; }
    public LocalDate getBusinessDate() { return businessDate; }
    public void setBusinessDate(LocalDate businessDate) { this.businessDate = businessDate; }
    public BigDecimal getMetricValue() { return metricValue; }
    public void setMetricValue(BigDecimal metricValue) { this.metricValue = metricValue; }
    public Long getSampleCount() { return sampleCount; }
    public void setSampleCount(Long sampleCount) { this.sampleCount = sampleCount; }
    public Long getSourceMaxId() { return sourceMaxId; }
    public void setSourceMaxId(Long sourceMaxId) { this.sourceMaxId = sourceMaxId; }
    public String getSourceDigest() { return sourceDigest; }
    public void setSourceDigest(String sourceDigest) { this.sourceDigest = sourceDigest; }
    public Long getRebuiltBy() { return rebuiltBy; }
    public void setRebuiltBy(Long rebuiltBy) { this.rebuiltBy = rebuiltBy; }
    public LocalDateTime getRebuiltAt() { return rebuiltAt; }
    public void setRebuiltAt(LocalDateTime rebuiltAt) { this.rebuiltAt = rebuiltAt; }
}
