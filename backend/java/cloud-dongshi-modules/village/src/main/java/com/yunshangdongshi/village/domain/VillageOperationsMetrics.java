package com.yunshangdongshi.village.domain;

import java.math.BigDecimal;

public class VillageOperationsMetrics {
    private Long orderCount;
    private Long paidOrderCount;
    private BigDecimal paidAmount;
    private Long pendingShipmentCount;
    private Long pendingAftersaleCount;
    private Long openLogisticsExceptionCount;
    private Long openLogisticsUrgeCount;
    private Long inventoryWarningCount;
    private Long pendingCancellationCount;
    private Long activeManagerCount;

    public Long getOrderCount() { return orderCount; }
    public void setOrderCount(Long orderCount) { this.orderCount = orderCount; }
    public Long getPaidOrderCount() { return paidOrderCount; }
    public void setPaidOrderCount(Long paidOrderCount) {
        this.paidOrderCount = paidOrderCount;
    }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }
    public Long getPendingShipmentCount() { return pendingShipmentCount; }
    public void setPendingShipmentCount(Long pendingShipmentCount) {
        this.pendingShipmentCount = pendingShipmentCount;
    }
    public Long getPendingAftersaleCount() { return pendingAftersaleCount; }
    public void setPendingAftersaleCount(Long pendingAftersaleCount) {
        this.pendingAftersaleCount = pendingAftersaleCount;
    }
    public Long getOpenLogisticsExceptionCount() {
        return openLogisticsExceptionCount;
    }
    public void setOpenLogisticsExceptionCount(Long value) {
        this.openLogisticsExceptionCount = value;
    }
    public Long getOpenLogisticsUrgeCount() { return openLogisticsUrgeCount; }
    public void setOpenLogisticsUrgeCount(Long openLogisticsUrgeCount) {
        this.openLogisticsUrgeCount = openLogisticsUrgeCount;
    }
    public Long getInventoryWarningCount() { return inventoryWarningCount; }
    public void setInventoryWarningCount(Long inventoryWarningCount) {
        this.inventoryWarningCount = inventoryWarningCount;
    }
    public Long getPendingCancellationCount() {
        return pendingCancellationCount;
    }
    public void setPendingCancellationCount(Long pendingCancellationCount) {
        this.pendingCancellationCount = pendingCancellationCount;
    }
    public Long getActiveManagerCount() { return activeManagerCount; }
    public void setActiveManagerCount(Long activeManagerCount) {
        this.activeManagerCount = activeManagerCount;
    }
}
