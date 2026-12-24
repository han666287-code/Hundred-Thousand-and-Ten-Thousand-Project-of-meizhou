package com.yunshangdongshi.identity.domain;

public class TeacherImportRow {
    private Long id;
    private Long batchId;
    private int rowNumber;
    private String teacherNo;
    private String teacherName;
    private String mobileHash;
    private String mobileLast4;
    private String validationStatus;
    private String validationCode;
    private String validationMessage;
    private Long resultTeacherId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBatchId() {
        return batchId;
    }

    public void setBatchId(Long batchId) {
        this.batchId = batchId;
    }

    public int getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(int rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getTeacherNo() {
        return teacherNo;
    }

    public void setTeacherNo(String teacherNo) {
        this.teacherNo = teacherNo;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    public String getMobileHash() {
        return mobileHash;
    }

    public void setMobileHash(String mobileHash) {
        this.mobileHash = mobileHash;
    }

    public String getMobileLast4() {
        return mobileLast4;
    }

    public void setMobileLast4(String mobileLast4) {
        this.mobileLast4 = mobileLast4;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public String getValidationCode() {
        return validationCode;
    }

    public void setValidationCode(String validationCode) {
        this.validationCode = validationCode;
    }

    public String getValidationMessage() {
        return validationMessage;
    }

    public void setValidationMessage(String validationMessage) {
        this.validationMessage = validationMessage;
    }

    public Long getResultTeacherId() {
        return resultTeacherId;
    }

    public void setResultTeacherId(Long resultTeacherId) {
        this.resultTeacherId = resultTeacherId;
    }
}
