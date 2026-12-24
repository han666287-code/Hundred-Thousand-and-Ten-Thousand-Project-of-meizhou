package com.yunshangdongshi.order.domain;

import java.math.BigDecimal;

public class OrderItemRecord {
    private Long id;
    private Long orderId;
    private Long productId;
    private String productName;
    private BigDecimal salePrice;
    private int quantity;
    private BigDecimal subtotal;

    public OrderItemRecord() {
    }

    public OrderItemRecord(
            Long id,
            Long orderId,
            Long productId,
            String productName,
            BigDecimal salePrice,
            int quantity,
            BigDecimal subtotal
    ) {
        this.id = id;
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.salePrice = salePrice;
        this.quantity = quantity;
        this.subtotal = subtotal;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
