package com.yunshangdongshi.automobile.domain;

public class AutomobileMetricCountRecord {
    private Long modelId;
    private String modelNo;
    private String modelName;
    private long metricCount;

    public Long getModelId() { return modelId; }
    public void setModelId(Long modelId) { this.modelId = modelId; }
    public String getModelNo() { return modelNo; }
    public void setModelNo(String modelNo) { this.modelNo = modelNo; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public long getMetricCount() { return metricCount; }
    public void setMetricCount(long metricCount) { this.metricCount = metricCount; }
}
