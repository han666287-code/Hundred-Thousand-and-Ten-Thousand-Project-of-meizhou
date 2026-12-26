package com.yunshangdongshi.system.domain;

import java.time.LocalDateTime;

public class ShareVisitRecord {
    private Long id;
    private String visitNo;
    private Long shareLinkId;
    private String shareCode;
    private Long visitorUserId;
    private LocalDateTime visitedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getVisitNo() { return visitNo; }
    public void setVisitNo(String visitNo) { this.visitNo = visitNo; }
    public Long getShareLinkId() { return shareLinkId; }
    public void setShareLinkId(Long shareLinkId) { this.shareLinkId = shareLinkId; }
    public String getShareCode() { return shareCode; }
    public void setShareCode(String shareCode) { this.shareCode = shareCode; }
    public Long getVisitorUserId() { return visitorUserId; }
    public void setVisitorUserId(Long visitorUserId) { this.visitorUserId = visitorUserId; }
    public LocalDateTime getVisitedAt() { return visitedAt; }
    public void setVisitedAt(LocalDateTime visitedAt) { this.visitedAt = visitedAt; }
}
