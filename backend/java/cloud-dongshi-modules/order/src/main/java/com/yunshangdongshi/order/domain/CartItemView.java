package com.yunshangdongshi.order.domain;

import java.math.BigDecimal;

public class CartItemView {
    private Long id;
    private Long userId;
    private Long villageId;
    private Long productId;
    private String productName;
    private String productStatus;
    private int quantity;
    private boolean selected;
    private BigDecimal addedPrice;
    private BigDecimal currentPrice;
    private BigDecimal subtotal;
    private BigDecimal priceDifference;
    private String priceChangeType;
    private int availableQuantity;
    private Integer purchaseLimit;
    private boolean valid;
    private String invalidCode;
    private String invalidReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getProductStatus() { return productStatus; }
    public void setProductStatus(String productStatus) { this.productStatus = productStatus; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
    public BigDecimal getAddedPrice() { return addedPrice; }
    public void setAddedPrice(BigDecimal addedPrice) { this.addedPrice = addedPrice; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(BigDecimal currentPrice) { this.currentPrice = currentPrice; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getPriceDifference() { return priceDifference; }
    public void setPriceDifference(BigDecimal priceDifference) { this.priceDifference = priceDifference; }
    public String getPriceChangeType() { return priceChangeType; }
    public void setPriceChangeType(String priceChangeType) { this.priceChangeType = priceChangeType; }
    public int getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(int availableQuantity) { this.availableQuantity = availableQuantity; }
    public Integer getPurchaseLimit() { return purchaseLimit; }
    public void setPurchaseLimit(Integer purchaseLimit) { this.purchaseLimit = purchaseLimit; }
    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }
    public String getInvalidCode() { return invalidCode; }
    public void setInvalidCode(String invalidCode) { this.invalidCode = invalidCode; }
    public String getInvalidReason() { return invalidReason; }
    public void setInvalidReason(String invalidReason) { this.invalidReason = invalidReason; }
}
