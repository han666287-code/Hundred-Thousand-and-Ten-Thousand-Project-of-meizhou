package com.yunshangdongshi.organization.domain;

public class DataScopeRow {
    private String scopeType;
    private Long targetOrganizationId;
    private Long targetVillageId;
    private String permissionCode;
    private String effect;

    public String getScopeType() {
        return scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    public Long getTargetOrganizationId() {
        return targetOrganizationId;
    }

    public void setTargetOrganizationId(Long targetOrganizationId) {
        this.targetOrganizationId = targetOrganizationId;
    }

    public Long getTargetVillageId() {
        return targetVillageId;
    }

    public void setTargetVillageId(Long targetVillageId) {
        this.targetVillageId = targetVillageId;
    }

    public String getPermissionCode() {
        return permissionCode;
    }

    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    public String getEffect() {
        return effect;
    }

    public void setEffect(String effect) {
        this.effect = effect;
    }
}
