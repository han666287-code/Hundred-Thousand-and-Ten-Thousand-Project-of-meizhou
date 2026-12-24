package com.yunshangdongshi.product.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
    private LocalDateTime scheduledOnAt;
    private LocalDateTime scheduledOffAt;
    private Long scheduledBy;
    private String moderationReason;
    private Long moderatedBy;
    private LocalDateTime moderatedAt;
    private List<Long> tagIds = new ArrayList<>();
    private List<String> mediaFileNos = new ArrayList<>();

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
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getPackageDescription() { return packageDescription; }
    public void setPackageDescription(String packageDescription) { this.packageDescription = packageDescription; }
    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }
    public Integer getPurchaseLimit() { return purchaseLimit; }
    public void setPurchaseLimit(Integer purchaseLimit) { this.purchaseLimit = purchaseLimit; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getScheduledOnAt() { return scheduledOnAt; }
    public void setScheduledOnAt(LocalDateTime scheduledOnAt) { this.scheduledOnAt = scheduledOnAt; }
    public LocalDateTime getScheduledOffAt() { return scheduledOffAt; }
    public void setScheduledOffAt(LocalDateTime scheduledOffAt) { this.scheduledOffAt = scheduledOffAt; }
    public Long getScheduledBy() { return scheduledBy; }
    public void setScheduledBy(Long scheduledBy) { this.scheduledBy = scheduledBy; }
    public String getModerationReason() { return moderationReason; }
    public void setModerationReason(String moderationReason) { this.moderationReason = moderationReason; }
    public Long getModeratedBy() { return moderatedBy; }
    public void setModeratedBy(Long moderatedBy) { this.moderatedBy = moderatedBy; }
    public LocalDateTime getModeratedAt() { return moderatedAt; }
    public void setModeratedAt(LocalDateTime moderatedAt) { this.moderatedAt = moderatedAt; }
    public List<Long> getTagIds() { return tagIds; }
    public void setTagIds(List<Long> tagIds) { this.tagIds = tagIds == null ? new ArrayList<>() : tagIds; }
    public List<String> getMediaFileNos() { return mediaFileNos; }
    public void setMediaFileNos(List<String> mediaFileNos) { this.mediaFileNos = mediaFileNos == null ? new ArrayList<>() : mediaFileNos; }
}



