package com.yunshangdongshi.inventory.domain;

public class InventoryStock {
    private Long id;
    private Long villageId;
    private Long productId;
    private int availableQuantity;
    private int reservedQuantity;
    private int soldQuantity;
    private Integer warningThreshold;
    private int version;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public int getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(int availableQuantity) { this.availableQuantity = availableQuantity; }
    public int getReservedQuantity() { return reservedQuantity; }
    public void setReservedQuantity(int reservedQuantity) { this.reservedQuantity = reservedQuantity; }
    public int getSoldQuantity() { return soldQuantity; }
    public void setSoldQuantity(int soldQuantity) { this.soldQuantity = soldQuantity; }
    public Integer getWarningThreshold() { return warningThreshold; }
    public void setWarningThreshold(Integer warningThreshold) { this.warningThreshold = warningThreshold; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
}
