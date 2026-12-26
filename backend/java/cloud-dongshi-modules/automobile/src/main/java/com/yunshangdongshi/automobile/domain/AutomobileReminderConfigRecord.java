package com.yunshangdongshi.automobile.domain;

import java.time.LocalDateTime;

public class AutomobileReminderConfigRecord {
    private Long id;
    private String configCode;
    private boolean enabled;
    private Integer unfollowedHours;
    private Long updatedBy;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigCode() { return configCode; }
    public void setConfigCode(String configCode) { this.configCode = configCode; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Integer getUnfollowedHours() { return unfollowedHours; }
    public void setUnfollowedHours(Integer unfollowedHours) { this.unfollowedHours = unfollowedHours; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
