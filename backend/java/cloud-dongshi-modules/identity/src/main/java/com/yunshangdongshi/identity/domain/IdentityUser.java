package com.yunshangdongshi.identity.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("identity_user")
public class IdentityUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String userNo;
    private String nickname;
    private String avatarUrl;
    private byte[] mobileEncrypted;
    private String mobileHash;
    private String mobileLast4;
    private String status;
    private LocalDateTime registeredAt;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUserNo() {
        return userNo;
    }

    public void setUserNo(String userNo) {
        this.userNo = userNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNickname() {
        return nickname;
    }

    public String getMobileHash() {
        return mobileHash;
    }

    public void setMobileEncrypted(byte[] mobileEncrypted) {
        this.mobileEncrypted = mobileEncrypted;
    }

    public void setMobileHash(String mobileHash) {
        this.mobileHash = mobileHash;
    }

    public void setMobileLast4(String mobileLast4) {
        this.mobileLast4 = mobileLast4;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }
}
