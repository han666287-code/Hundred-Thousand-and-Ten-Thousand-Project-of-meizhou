package com.yunshangdongshi.identity.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("identity_user_address")
public class UserAddress {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String receiverName;
    private byte[] receiverMobileEncrypted;
    private String receiverMobileHash;
    private String receiverMobileLast4;
    private String province;
    private String city;
    private String district;
    private String detailAddress;
    @TableField("is_default")
    private boolean defaultAddress;
    private String status;

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public String getReceiverMobileLast4() {
        return receiverMobileLast4;
    }

    public byte[] getReceiverMobileEncrypted() {
        return receiverMobileEncrypted;
    }

    public String getProvince() {
        return province;
    }

    public String getCity() {
        return city;
    }

    public String getDistrict() {
        return district;
    }

    public String getDetailAddress() {
        return detailAddress;
    }

    public boolean isDefaultAddress() {
        return defaultAddress;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public void setReceiverMobileEncrypted(byte[] receiverMobileEncrypted) {
        this.receiverMobileEncrypted = receiverMobileEncrypted;
    }

    public void setReceiverMobileHash(String receiverMobileHash) {
        this.receiverMobileHash = receiverMobileHash;
    }

    public void setReceiverMobileLast4(String receiverMobileLast4) {
        this.receiverMobileLast4 = receiverMobileLast4;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public void setDetailAddress(String detailAddress) {
        this.detailAddress = detailAddress;
    }

    public void setDefaultAddress(boolean defaultAddress) {
        this.defaultAddress = defaultAddress;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }
}
