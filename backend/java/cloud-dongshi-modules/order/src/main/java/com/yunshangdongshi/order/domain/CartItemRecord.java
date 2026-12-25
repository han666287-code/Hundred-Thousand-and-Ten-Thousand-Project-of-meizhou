package com.yunshangdongshi.order.domain;

import java.math.BigDecimal;

public class CartItemRecord {
    private Long id;
    private Long userId;
    private Long villageId;
    private Long productId;
    private int quantity;
    private BigDecimal addedPrice;
    private boolean selected;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getAddedPrice() { return addedPrice; }
    public void setAddedPrice(BigDecimal addedPrice) { this.addedPrice = addedPrice; }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
}
