package com.yunshangdongshi.infrastructure.idempotency;

public class IdempotencyRecord {
    private Long id;
    private String requestHash;
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRequestHash() { return requestHash; }
    public void setRequestHash(String requestHash) { this.requestHash = requestHash; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
