package com.yunshangdongshi.aftersale.application;

import com.yunshangdongshi.aftersale.domain.AftersaleEvidenceRecord;
import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import com.yunshangdongshi.aftersale.persistence.AftersaleEvidenceMapper;
import com.yunshangdongshi.aftersale.persistence.AftersaleMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.application.FileService;
import com.yunshangdongshi.system.domain.FileMetadataRecord;
import com.yunshangdongshi.village.application.VillageService;
import com.yunshangdongshi.village.application.VillageOperationalAccessService;
import com.yunshangdongshi.village.domain.VillageRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AftersaleEvidenceService {
    private final AftersaleMapper caseMapper;
    private final AftersaleEvidenceMapper evidenceMapper;
    private final FileService fileService;
    private final PermissionService permissionService;
    private final AftersaleActionService actionService;
    private final VillageOperationalAccessService operationalAccess;
    private final VillageService villageService;

    public AftersaleEvidenceService(
            AftersaleMapper caseMapper,
            AftersaleEvidenceMapper evidenceMapper,
            FileService fileService,
            PermissionService permissionService,
            AftersaleActionService actionService,
            VillageOperationalAccessService operationalAccess,
            VillageService villageService
    ) {
        this.caseMapper = caseMapper;
        this.evidenceMapper = evidenceMapper;
        this.fileService = fileService;
        this.permissionService = permissionService;
        this.actionService = actionService;
        this.operationalAccess = operationalAccess;
        this.villageService = villageService;
    }

    public void attachInitialEvidence(
            AftersaleRecord aftersale,
            long userId,
            List<String> fileNos
    ) {
        boolean duplicate = storeEvidence(
                aftersale, userId, fileNos, "INITIAL", null
        );
        if (duplicate) {
            markDuplicateRisk(aftersale, "初始凭证与历史售后凭证完全相同");
        }
    }

    @Transactional
    public List<AftersaleEvidenceRecord> submitSupplement(
            long userId,
            String aftersaleNo,
            List<String> fileNos,
            String note
    ) {
        AftersaleRecord record = requireOwnedRecord(userId, aftersaleNo);
        if (!"WAITING_SUPPLEMENT".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前售后单未等待补充材料");
        }
        boolean duplicate = storeEvidence(record, userId, fileNos, "SUPPLEMENT", note);
        if (caseMapper.submitSupplement(aftersaleNo) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后补充状态更新失败");
        }
        if (duplicate) {
            markDuplicateRisk(record, "补充凭证与历史售后凭证完全相同");
        }
        actionService.record(
                record, userId, "SUBMIT_SUPPLEMENT",
                "WAITING_SUPPLEMENT", "PENDING", normalizeText(note, 1000)
        );
        return evidenceMapper.list(aftersaleNo);
    }

    @Transactional
    public void requestSupplement(long operatorUserId, String aftersaleNo, String reason) {
        AftersaleRecord record = requireOperationalRecord(
                operatorUserId, aftersaleNo
        );
        if (!"PENDING".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前售后单不能要求补充材料");
        }
        String normalizedReason = requireReason(reason, 1000, "要求补充材料必须填写原因");
        if (caseMapper.requestSupplement(aftersaleNo) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后补充状态更新失败");
        }
        actionService.record(
                record, operatorUserId, "REQUEST_SUPPLEMENT",
                "PENDING", "WAITING_SUPPLEMENT", normalizedReason
        );
    }

    @Transactional
    public void waiveEvidence(long operatorUserId, String aftersaleNo, String reason) {
        AftersaleRecord record = requireOperationalRecord(
                operatorUserId, aftersaleNo
        );
        if (!"PENDING".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前售后单不能豁免凭证");
        }
        if (evidenceMapper.count(aftersaleNo) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单已有凭证，无需豁免");
        }
        String normalizedReason = requireReason(reason, 500, "豁免凭证必须填写原因");
        if (record.isEvidenceExempt()) {
            return;
        }
        if (caseMapper.waiveEvidence(aftersaleNo, normalizedReason) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "凭证豁免状态更新失败");
        }
        actionService.record(
                record, operatorUserId, "WAIVE_EVIDENCE",
                "PENDING", "PENDING", normalizedReason
        );
    }

    @Transactional
    public void reviewDuplicateRisk(
            long operatorUserId,
            String aftersaleNo,
            String decision,
            String reason
    ) {
        AftersaleRecord record = requireOperationalRecord(
                operatorUserId, aftersaleNo
        );
        if (!"SUSPECTED".equals(record.getDuplicateRiskStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单当前没有待核查的重复风险");
        }
        String normalizedReason = requireReason(reason, 500, "重复风险核查必须填写依据");
        String riskStatus;
        String targetStatus;
        if ("CLEAR_DUPLICATE".equals(decision)) {
            riskStatus = "CLEARED";
            targetStatus = record.getStatus();
            evidenceMapper.updateSuspectedStatus(aftersaleNo, "CLEARED");
        } else if ("CONFIRM_DUPLICATE".equals(decision)) {
            riskStatus = "CONFIRMED";
            targetStatus = "PENDING".equals(record.getStatus()) ? "REJECTED" : record.getStatus();
            evidenceMapper.updateSuspectedStatus(aftersaleNo, "CONFIRMED");
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "重复风险核查结果不合法");
        }
        if (caseMapper.reviewDuplicateRisk(
                aftersaleNo, riskStatus, targetStatus, normalizedReason, record.getStatus()
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "重复风险核查状态更新失败");
        }
        actionService.record(
                record, operatorUserId, "REVIEW_DUPLICATE_RISK",
                record.getStatus(), targetStatus, normalizedReason
        );
    }

    @Transactional
    public void disputeResult(
            long userId,
            String aftersaleNo,
            String reason,
            List<String> fileNos
    ) {
        AftersaleRecord record = requireOwnedRecord(userId, aftersaleNo);
        if (!"COMPLETED".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后尚未完成，不能提出异议");
        }
        if (Boolean.TRUE.equals(record.getUserConfirmed())) {
            throw new BusinessException(ErrorCode.CONFLICT, "已确认的售后结果不能再次提出异议");
        }
        if (!"NONE".equals(record.getDisputeStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "该售后结果已提出异议");
        }
        String normalizedReason = requireReason(reason, 1000, "提出异议必须填写原因");
        boolean duplicate = storeEvidence(record, userId, fileNos, "DISPUTE", normalizedReason);
        if (caseMapper.openDispute(aftersaleNo, userId, normalizedReason) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后异议状态更新失败");
        }
        if (duplicate) {
            markDuplicateRisk(record, "异议凭证与历史售后凭证完全相同");
        }
        actionService.record(
                record, userId, "DISPUTE_RESULT",
                "COMPLETED", "COMPLETED", normalizedReason
        );
    }

    public void assertReadyForProcessing(AftersaleRecord record) {
        if ("SUSPECTED".equals(record.getDuplicateRiskStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "疑似重复凭证需人工核查");
        }
        if ("CONFIRMED".equals(record.getDuplicateRiskStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "人工已确认重复凭证，不能处理");
        }
        if (!record.isEvidenceExempt() && evidenceMapper.count(record.getAftersaleNo()) == 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单缺少凭证，需补充或由负责人记录原因后豁免");
        }
    }

    public List<AftersaleEvidenceRecord> listForUser(long userId, String aftersaleNo) {
        AftersaleRecord record = caseMapper.select(aftersaleNo);
        if (record == null || record.getUserId() == null || record.getUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return evidenceMapper.list(aftersaleNo);
    }

    public List<AftersaleEvidenceRecord> listForAdmin(long operatorUserId, String aftersaleNo) {
        requireReadableRecord(operatorUserId, aftersaleNo);
        return evidenceMapper.list(aftersaleNo);
    }

    public List<AftersaleEvidenceRecord> list(String aftersaleNo) {
        return evidenceMapper.list(aftersaleNo);
    }

    private boolean storeEvidence(
            AftersaleRecord aftersale,
            long uploaderUserId,
            List<String> fileNos,
            String sourceType,
            String note
    ) {
        List<String> normalized = normalizeFileNos(fileNos);
        List<FileMetadataRecord> files = new ArrayList<>();
        boolean hasImage = false;
        VillageRecord village = villageService.findById(aftersale.getVillageId());
        if (village == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后所属村庄不存在");
        }
        for (String fileNo : normalized) {
            if (evidenceMapper.selectByFile(aftersale.getAftersaleNo(), fileNo) != null) {
                throw new BusinessException(ErrorCode.CONFLICT, "该文件已作为当前售后凭证提交");
            }
            FileMetadataRecord metadata = fileService.bindEvidenceScope(
                    uploaderUserId,
                    fileNo,
                    village.getOrganizationId(),
                    aftersale.getVillageId()
            );
            files.add(metadata);
            hasImage = hasImage || metadata.getMimeType().startsWith("image/");
        }
        if (!hasImage) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "售后凭证至少需要一张图片");
        }

        boolean duplicate = false;
        String normalizedNote = normalizeText(note, 500);
        Map<String, String> seenSha = new HashMap<>();
        for (FileMetadataRecord metadata : files) {
            AftersaleEvidenceRecord evidence = new AftersaleEvidenceRecord();
            evidence.setEvidenceNo("AFE-" + UUID.randomUUID());
            String matched = seenSha.get(metadata.getSha256());
            if (matched == null) {
                matched = evidenceMapper.findHistoricalDuplicate(
                        aftersale.getUserId(), aftersale.getAftersaleNo(), metadata.getSha256()
                );
            }
            if (matched == null) {
                seenSha.put(metadata.getSha256(), evidence.getEvidenceNo());
            }
            evidence.setAftersaleNo(aftersale.getAftersaleNo());
            evidence.setVillageId(aftersale.getVillageId());
            evidence.setFileNo(metadata.getFileNo());
            evidence.setEvidenceType(metadata.getMimeType().startsWith("image/") ? "IMAGE" : "VIDEO");
            evidence.setSourceType(sourceType);
            evidence.setUploaderUserId(uploaderUserId);
            evidence.setSha256(metadata.getSha256());
            evidence.setDuplicateStatus(matched == null ? "NONE" : "SUSPECTED");
            evidence.setMatchedEvidenceNo(matched);
            evidence.setNote(normalizedNote);
            evidenceMapper.insert(evidence);
            duplicate = duplicate || matched != null;
        }
        return duplicate;
    }

    private List<String> normalizeFileNos(List<String> fileNos) {
        if (fileNos == null || fileNos.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "售后凭证至少需要一张图片");
        }
        Set<String> seen = new HashSet<>();
        List<String> normalized = new ArrayList<>();
        for (String fileNo : fileNos) {
            if (fileNo == null || fileNo.isBlank() || !seen.add(fileNo.trim())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "售后凭证文件编号不合法");
            }
            normalized.add(fileNo.trim());
        }
        return normalized;
    }

    private void markDuplicateRisk(AftersaleRecord record, String reason) {
        if (caseMapper.markDuplicateRisk(record.getAftersaleNo(), reason) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后重复风险状态更新失败");
        }
    }

    private AftersaleRecord requireOwnedRecord(long userId, String aftersaleNo) {
        AftersaleRecord record = caseMapper.select(aftersaleNo);
        if (record == null || record.getUserId() == null || record.getUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return record;
    }

    private AftersaleRecord requireOperationalRecord(
            long operatorUserId,
            String aftersaleNo
    ) {
        AftersaleRecord record = caseMapper.select(aftersaleNo);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        operationalAccess.requireOperate(
                operatorUserId, "aftersale:manage", record.getVillageId()
        );
        return record;
    }

    private AftersaleRecord requireReadableRecord(
            long operatorUserId,
            String aftersaleNo
    ) {
        AftersaleRecord record = caseMapper.select(aftersaleNo);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(
                operatorUserId, "aftersale:manage", null, record.getVillageId(), null
        );
        return record;
    }

    private String requireReason(String reason, int maxLength, String message) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return normalizeText(reason, maxLength);
    }

    private String normalizeText(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        return normalized.length() > maxLength ? normalized.substring(0, maxLength) : normalized;
    }
}
