package com.yunshangdongshi.aftersale.domain;

public class AftersaleRecord {
    private Long id;
    private String aftersaleNo;
    private String orderNo;
    private Long orderItemId;
    private Long villageId;
    private Long userId;
    private String aftersaleType;
    private String reason;
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAftersaleNo() { return aftersaleNo; }
    public void setAftersaleNo(String aftersaleNo) { this.aftersaleNo = aftersaleNo; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public void setAftersaleType(String aftersaleType) { this.aftersaleType = aftersaleType; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
