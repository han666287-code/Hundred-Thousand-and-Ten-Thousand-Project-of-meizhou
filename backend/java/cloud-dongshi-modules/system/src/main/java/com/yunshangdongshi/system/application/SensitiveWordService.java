package com.yunshangdongshi.system.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.SensitiveWordHistoryRecord;
import com.yunshangdongshi.system.domain.SensitiveWordRuleRecord;
import com.yunshangdongshi.system.persistence.SensitiveWordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class SensitiveWordService {
    private static final Set<String> SEVERITIES = Set.of("BLOCKED", "SUSPICIOUS");
    private static final Set<String> STATUSES = Set.of("ACTIVE", "DISABLED");
    private final SensitiveWordMapper mapper;
    private final PermissionService permissionService;

    public SensitiveWordService(SensitiveWordMapper mapper, PermissionService permissionService) {
        this.mapper = mapper;
        this.permissionService = permissionService;
    }

    public List<SensitiveWordRuleRecord> listRules(long operatorUserId, String status) {
        requireManage(operatorUserId);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim();
        return mapper.listRules(normalizedStatus);
    }

    @Transactional
    public SensitiveWordRuleRecord createRule(long operatorUserId, String word, String severity) {
        requireManage(operatorUserId);
        String normalizedWord = validateWord(word);
        String normalizedSeverity = validateSeverity(severity);
        if (mapper.selectByWord(normalizedWord) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "敏感词已存在");
        }
        SensitiveWordRuleRecord rule = new SensitiveWordRuleRecord();
        rule.setWord(normalizedWord);
        rule.setSeverity(normalizedSeverity);
        rule.setStatus("ACTIVE");
        rule.setUpdatedBy(operatorUserId);
        mapper.insertRule(rule);
        mapper.insertHistory(rule.getId(), normalizedWord, normalizedSeverity, "ACTIVE", 1, operatorUserId);
        return mapper.selectRule(rule.getId());
    }

    @Transactional
    public SensitiveWordRuleRecord updateRule(
            long operatorUserId,
            long ruleId,
            String word,
            String severity,
            String status
    ) {
        requireManage(operatorUserId);
        SensitiveWordRuleRecord existing = mapper.selectRule(ruleId);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String normalizedWord = validateWord(word);
        String normalizedSeverity = validateSeverity(severity);
        String normalizedStatus = status == null || status.isBlank() ? "ACTIVE" : status.trim();
        if (!STATUSES.contains(normalizedStatus)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "敏感词状态不合法");
        }
        SensitiveWordRuleRecord sameWord = mapper.selectByWord(normalizedWord);
        if (sameWord != null && sameWord.getId() != ruleId) {
            throw new BusinessException(ErrorCode.CONFLICT, "敏感词已存在");
        }
        if (mapper.updateRule(ruleId, normalizedWord, normalizedSeverity, normalizedStatus, operatorUserId) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "敏感词更新失败");
        }
        SensitiveWordRuleRecord updated = mapper.selectRule(ruleId);
        mapper.insertHistory(
                ruleId, updated.getWord(), updated.getSeverity(), updated.getStatus(),
                updated.getVersion(), operatorUserId
        );
        return updated;
    }

    public List<SensitiveWordHistoryRecord> listHistory(long operatorUserId, long ruleId) {
        requireManage(operatorUserId);
        if (mapper.selectRule(ruleId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return mapper.listHistory(ruleId);
    }

    public String evaluate(String text) {
        if (text == null || text.isBlank()) {
            return "CLEAN";
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        boolean suspicious = false;
        for (SensitiveWordRuleRecord rule : mapper.listActiveRules()) {
            String word = rule.getWord() == null ? "" : rule.getWord().trim().toLowerCase(Locale.ROOT);
            if (word.isEmpty() || !normalized.contains(word)) {
                continue;
            }
            if ("BLOCKED".equals(rule.getSeverity())) {
                return "BLOCKED";
            }
            if ("SUSPICIOUS".equals(rule.getSeverity())) {
                suspicious = true;
            }
        }
        return suspicious ? "SUSPICIOUS" : "CLEAN";
    }

    private void requireManage(long operatorUserId) {
        permissionService.requireAccess(operatorUserId, "product:dictionary:manage", null, null, null);
    }

    private String validateWord(String word) {
        if (word == null || word.isBlank() || word.trim().length() > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "敏感词内容不合法");
        }
        return word.trim();
    }

    private String validateSeverity(String severity) {
        if (severity == null || !SEVERITIES.contains(severity)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "敏感词级别不合法");
        }
        return severity;
    }
}
