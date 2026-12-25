package com.yunshangdongshi.aftersale.domain;

import java.time.LocalDateTime;

public class AftersaleEvidenceRecord {
    private Long id;
    private String evidenceNo;
    private String aftersaleNo;
    private Long villageId;
    private String fileNo;
    private String evidenceType;
    private String sourceType;
    private Long uploaderUserId;
    private String sha256;
    private String duplicateStatus;
    private String matchedEvidenceNo;
    private String note;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEvidenceNo() { return evidenceNo; }
    public void setEvidenceNo(String evidenceNo) { this.evidenceNo = evidenceNo; }
    public String getAftersaleNo() { return aftersaleNo; }
    public void setAftersaleNo(String aftersaleNo) { this.aftersaleNo = aftersaleNo; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }
    public String getFileNo() { return fileNo; }
    public void setFileNo(String fileNo) { this.fileNo = fileNo; }
    public String getEvidenceType() { return evidenceType; }
    public void setEvidenceType(String evidenceType) { this.evidenceType = evidenceType; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Long getUploaderUserId() { return uploaderUserId; }
    public void setUploaderUserId(Long uploaderUserId) { this.uploaderUserId = uploaderUserId; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
    public String getDuplicateStatus() { return duplicateStatus; }
    public void setDuplicateStatus(String duplicateStatus) { this.duplicateStatus = duplicateStatus; }
    public String getMatchedEvidenceNo() { return matchedEvidenceNo; }
    public void setMatchedEvidenceNo(String matchedEvidenceNo) { this.matchedEvidenceNo = matchedEvidenceNo; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
