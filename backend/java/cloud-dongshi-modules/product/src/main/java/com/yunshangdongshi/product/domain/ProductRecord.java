package com.yunshangdongshi.product.domain;

import java.math.BigDecimal;

public class ProductRecord {
    private Long id;
    private String productNo;
    private Long villageId;
    private Long categoryId;
    private String name;
    private String subtitle;
    private String description;
    private String origin;
    private String packageDescription;
    private BigDecimal salePrice;
    private String unit;
    private int stockQuantity;
    private Integer purchaseLimit;
    private String status;
    private Long createdBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getProductNo() { return productNo; }
    public void setProductNo(String productNo) { this.productNo = productNo; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public void setDescription(String description) { this.description = description; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public void setPackageDescription(String packageDescription) { this.packageDescription = packageDescription; }
    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }
    public void setPurchaseLimit(Integer purchaseLimit) { this.purchaseLimit = purchaseLimit; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
}
