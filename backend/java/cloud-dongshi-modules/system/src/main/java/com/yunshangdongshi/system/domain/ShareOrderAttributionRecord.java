package com.yunshangdongshi.system.domain;

import java.time.LocalDateTime;

public class ShareOrderAttributionRecord {
    private Long id;
    private String attributionNo;
    private Long shareLinkId;
    private String shareCode;
    private Long sharerUserId;
    private String orderNo;
    private Long orderUserId;
    private Long villageId;
    private String targetType;
    private Long targetId;
    private String targetNo;
    private String source;
    private LocalDateTime attributedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAttributionNo() { return attributionNo; }
    public void setAttributionNo(String attributionNo) { this.attributionNo = attributionNo; }
    public Long getShareLinkId() { return shareLinkId; }
    public void setShareLinkId(Long shareLinkId) { this.shareLinkId = shareLinkId; }
    public String getShareCode() { return shareCode; }
    public void setShareCode(String shareCode) { this.shareCode = shareCode; }
    public Long getSharerUserId() { return sharerUserId; }
    public void setSharerUserId(Long sharerUserId) { this.sharerUserId = sharerUserId; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getOrderUserId() { return orderUserId; }
    public void setOrderUserId(Long orderUserId) { this.orderUserId = orderUserId; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public String getTargetNo() { return targetNo; }
    public void setTargetNo(String targetNo) { this.targetNo = targetNo; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public LocalDateTime getAttributedAt() { return attributedAt; }
    public void setAttributedAt(LocalDateTime attributedAt) { this.attributedAt = attributedAt; }
}
