package com.yunshangdongshi.system.domain;

public class MetricDefinitionRecord {
    private Long id;
    private String metricCode;
    private String metricVersion;
    private String metricName;
    private String domainCode;
    private String scopeType;
    private String aggregationType;
    private String requiredPermission;
    private String unit;
    private String sourceTables;
    private String definitionText;
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }
    public String getMetricVersion() { return metricVersion; }
    public void setMetricVersion(String metricVersion) { this.metricVersion = metricVersion; }
    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }
    public String getDomainCode() { return domainCode; }
    public void setDomainCode(String domainCode) { this.domainCode = domainCode; }
    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }
    public String getAggregationType() { return aggregationType; }
    public void setAggregationType(String aggregationType) { this.aggregationType = aggregationType; }
    public String getRequiredPermission() { return requiredPermission; }
    public void setRequiredPermission(String requiredPermission) { this.requiredPermission = requiredPermission; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getSourceTables() { return sourceTables; }
    public void setSourceTables(String sourceTables) { this.sourceTables = sourceTables; }
    public String getDefinitionText() { return definitionText; }
    public void setDefinitionText(String definitionText) { this.definitionText = definitionText; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
