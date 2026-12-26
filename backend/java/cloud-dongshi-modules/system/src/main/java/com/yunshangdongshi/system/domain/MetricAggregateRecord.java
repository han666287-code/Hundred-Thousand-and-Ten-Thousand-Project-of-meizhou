package com.yunshangdongshi.system.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public class MetricAggregateRecord {
    private String metricCode;
    private String scopeType;
    private Long scopeId;
    private LocalDate businessDate;
    private BigDecimal metricValue;
    private Long sampleCount;
    private Long sourceMaxId;

    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }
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
}
