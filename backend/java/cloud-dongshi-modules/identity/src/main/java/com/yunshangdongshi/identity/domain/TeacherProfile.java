package com.yunshangdongshi.identity.domain;

public class TeacherProfile {
    private Long id;
    private String teacherNo;
    private Long userId;
    private Long organizationId;
    private String prebuiltName;
    private String mobileHash;
    private String status;

    public Long getId() {
        return id;
    }

    public String getPrebuiltName() {
        return prebuiltName;
    }

    public String getStatus() {
        return status;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTeacherNo(String teacherNo) {
        this.teacherNo = teacherNo;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setPrebuiltName(String prebuiltName) {
        this.prebuiltName = prebuiltName;
    }

    public void setMobileHash(String mobileHash) {
        this.mobileHash = mobileHash;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
