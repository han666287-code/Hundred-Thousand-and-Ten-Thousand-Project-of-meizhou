package com.yunshangdongshi.system.domain;

import java.math.BigDecimal;

public class AnalyticsSummaryRecord {
    private String metricCode;
    private String metricVersion;
    private String domainCode;
    private String scopeType;
    private Long scopeId;
    private BigDecimal metricValue;
    private Long sampleCount;
    private Long dayCount;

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
    public BigDecimal getMetricValue() { return metricValue; }
    public void setMetricValue(BigDecimal metricValue) { this.metricValue = metricValue; }
    public Long getSampleCount() { return sampleCount; }
    public void setSampleCount(Long sampleCount) { this.sampleCount = sampleCount; }
    public Long getDayCount() { return dayCount; }
    public void setDayCount(Long dayCount) { this.dayCount = dayCount; }
}
