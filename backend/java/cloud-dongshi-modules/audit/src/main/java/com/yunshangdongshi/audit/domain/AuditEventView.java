package com.yunshangdongshi.audit.domain;

import java.time.LocalDateTime;

public class AuditEventView {
    private Long id;
    private String eventNo;
    private Long operatorUserId;
    private Long organizationId;
    private Long villageId;
    private String moduleCode;
    private String actionCode;
    private String objectType;
    private String objectId;
    private String result;
    private String reason;
    private String beforeSummary;
    private String afterSummary;
    private String requestId;
    private LocalDateTime occurredAt;

    public String getEventNo() {
        return eventNo;
    }

    public void setEventNo(String eventNo) {
        this.eventNo = eventNo;
    }

    public Long getOperatorUserId() {
        return operatorUserId;
    }

    public void setOperatorUserId(Long operatorUserId) {
        this.operatorUserId = operatorUserId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setVillageId(Long villageId) {
        this.villageId = villageId;
    }

    public void setModuleCode(String moduleCode) {
        this.moduleCode = moduleCode;
    }

    public void setActionCode(String actionCode) {
        this.actionCode = actionCode;
    }

    public void setObjectType(String objectType) {
        this.objectType = objectType;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public void setBeforeSummary(String beforeSummary) {
        this.beforeSummary = beforeSummary;
    }

    public void setAfterSummary(String afterSummary) {
        this.afterSummary = afterSummary;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }
}
