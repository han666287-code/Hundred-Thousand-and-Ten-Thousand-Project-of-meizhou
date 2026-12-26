package com.yunshangdongshi.automobile.domain;

import java.time.LocalDateTime;

public class AutomobileFollowUpRecord {
    private Long id;
    private String followUpNo;
    private Long leadId;
    private Long operatorUserId;
    private String content;
    private LocalDateTime nextFollowUpAt;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFollowUpNo() { return followUpNo; }
    public void setFollowUpNo(String followUpNo) { this.followUpNo = followUpNo; }
    public Long getLeadId() { return leadId; }
    public void setLeadId(Long leadId) { this.leadId = leadId; }
    public Long getOperatorUserId() { return operatorUserId; }
    public void setOperatorUserId(Long operatorUserId) { this.operatorUserId = operatorUserId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getNextFollowUpAt() { return nextFollowUpAt; }
    public void setNextFollowUpAt(LocalDateTime nextFollowUpAt) { this.nextFollowUpAt = nextFollowUpAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
