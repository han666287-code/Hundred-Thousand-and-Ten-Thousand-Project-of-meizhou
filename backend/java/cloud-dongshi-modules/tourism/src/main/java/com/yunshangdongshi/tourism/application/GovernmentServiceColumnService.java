package com.yunshangdongshi.tourism.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.tourism.domain.GovernmentServiceColumnRecord;
import com.yunshangdongshi.tourism.persistence.GovernmentServiceColumnMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class GovernmentServiceColumnService {
    public static final String READ_PERMISSION = "government:read";
    public static final String MANAGE_PERMISSION = "government:manage";

    private static final Set<String> ACCESS_TYPES = Set.of(
            "INFORMATION", "EXTERNAL_REDIRECT"
    );
    private static final Set<String> STATUSES = Set.of("ENABLED", "DISABLED");

    private final GovernmentServiceColumnMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public GovernmentServiceColumnService(
            GovernmentServiceColumnMapper mapper,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    public List<PublicColumnView> listPublicColumns() {
        return mapper.selectPublic().stream()
                .map(this::toPublicView)
                .toList();
    }

    public PublicColumnView getPublicColumn(String columnNo) {
        GovernmentServiceColumnRecord column = mapper.selectByNo(
                requiredText(columnNo, "栏目编号", 64)
        );
        if (column == null || !"ENABLED".equals(column.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return toPublicView(column);
    }

    public List<AdminColumnView> listAdminColumns(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId,
                READ_PERMISSION,
                null,
                null,
                null
        );
        return mapper.selectAdmin().stream()
                .map(this::toAdminView)
                .toList();
    }

    @Transactional
    public AdminColumnView createColumn(
            long operatorUserId,
            ColumnCommand command
    ) {
        requireManage(operatorUserId);
        ValidatedColumn validated = validate(command);
        GovernmentServiceColumnRecord column =
                new GovernmentServiceColumnRecord();
        column.setColumnNo("GOV-" + UUID.randomUUID());
        apply(column, validated);
        column.setCreatedBy(operatorUserId);
        column.setUpdatedBy(operatorUserId);
        column.setCreatedAt(now());
        mapper.insert(column);
        audit(
                operatorUserId,
                "CREATE_GOVERNMENT_COLUMN",
                column.getColumnNo(),
                column.getAccessType() + ";" + column.getStatus()
        );
        return toAdminView(mapper.selectByNo(column.getColumnNo()));
    }

    @Transactional
    public AdminColumnView updateColumn(
            long operatorUserId,
            String columnNo,
            ColumnCommand command
    ) {
        requireManage(operatorUserId);
        GovernmentServiceColumnRecord existing = mapper.selectByNo(
                requiredText(columnNo, "栏目编号", 64)
        );
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        ValidatedColumn validated = validate(command);
        apply(existing, validated);
        existing.setUpdatedBy(operatorUserId);
        mapper.update(existing);
        audit(
                operatorUserId,
                "UPDATE_GOVERNMENT_COLUMN",
                existing.getColumnNo(),
                existing.getAccessType() + ";" + existing.getStatus()
        );
        return toAdminView(mapper.selectByNo(existing.getColumnNo()));
    }

    private ValidatedColumn validate(ColumnCommand command) {
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "政务栏目不能为空");
        }
        String title = requiredText(command.title(), "栏目标题", 200);
        String summary = optionalText(command.summary(), 1000);
        String accessType = normalizeAccessType(command.accessType());
        String sourceName = requiredText(command.sourceName(), "来源名称", 200);
        String responsibleSubject = requiredText(
                command.responsibleSubject(),
                "责任主体",
                200
        );
        String status = normalizeStatus(command.status());
        String information = optionalText(command.information(), 100000);
        String externalUrl = optionalText(command.externalUrl(), 1000);
        String jumpNotice = optionalText(command.jumpNotice(), 1000);

        if ("INFORMATION".equals(accessType)) {
            information = requiredText(information, "政务信息正文", 100000);
            if (externalUrl != null || jumpNotice != null) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "信息展示栏目不能配置外部跳转字段"
                );
            }
        } else {
            if (information != null) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "外部跳转栏目不能配置平台内办理或信息正文"
                );
            }
            externalUrl = validateExternalUrl(externalUrl);
            jumpNotice = requiredText(jumpNotice, "跳转提示", 1000);
        }
        return new ValidatedColumn(
                title,
                summary,
                accessType,
                information,
                externalUrl,
                jumpNotice,
                sourceName,
                responsibleSubject,
                status,
                command.sortOrder() == null ? 0 : command.sortOrder()
        );
    }

    private void apply(
            GovernmentServiceColumnRecord column,
            ValidatedColumn validated
    ) {
        column.setTitle(validated.title());
        column.setSummary(validated.summary());
        column.setAccessType(validated.accessType());
        column.setInformation(validated.information());
        column.setExternalUrl(validated.externalUrl());
        column.setJumpNotice(validated.jumpNotice());
        column.setSourceName(validated.sourceName());
        column.setResponsibleSubject(validated.responsibleSubject());
        column.setStatus(validated.status());
        column.setSortOrder(validated.sortOrder());
    }

    private String validateExternalUrl(String value) {
        String normalized = requiredText(value, "外部地址", 1000);
        try {
            URI uri = URI.create(normalized);
            String scheme = uri.getScheme() == null
                    ? null : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!List.of("http", "https").contains(scheme)
                    || uri.getHost() == null
                    || uri.getHost().isBlank()
                    || uri.getUserInfo() != null) {
                throw new IllegalArgumentException("unsupported uri");
            }
            return uri.toASCIIString();
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "外部地址必须为不含用户信息的 http/https 地址"
            );
        }
    }

    private String normalizeAccessType(String value) {
        String normalized = requiredText(value, "栏目类型", 32)
                .toUpperCase(Locale.ROOT);
        if (!ACCESS_TYPES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "栏目类型不合法");
        }
        return normalized;
    }

    private String normalizeStatus(String value) {
        if (value == null || value.isBlank()) {
            return "DISABLED";
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "栏目状态不合法");
        }
        return normalized;
    }

    private void requireManage(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId,
                MANAGE_PERMISSION,
                null,
                null,
                null
        );
    }

    private PublicColumnView toPublicView(
            GovernmentServiceColumnRecord column
    ) {
        return new PublicColumnView(
                column.getColumnNo(),
                column.getTitle(),
                column.getSummary(),
                column.getAccessType(),
                column.getInformation(),
                column.getExternalUrl(),
                column.getJumpNotice(),
                column.getSourceName(),
                column.getResponsibleSubject(),
                column.getSortOrder(),
                false
        );
    }

    private AdminColumnView toAdminView(
            GovernmentServiceColumnRecord column
    ) {
        return new AdminColumnView(
                column.getColumnNo(),
                column.getTitle(),
                column.getSummary(),
                column.getAccessType(),
                column.getInformation(),
                column.getExternalUrl(),
                column.getJumpNotice(),
                column.getSourceName(),
                column.getResponsibleSubject(),
                column.getStatus(),
                column.getSortOrder(),
                false,
                column.getCreatedBy(),
                column.getUpdatedBy(),
                column.getCreatedAt(),
                column.getUpdatedAt()
        );
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private String requiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return normalized;
    }

    private String optionalText(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文本长度超过限制");
        }
        return normalized;
    }

    private void audit(
            long operatorUserId,
            String actionCode,
            String columnNo,
            String reason
    ) {
        auditService.record(
                operatorUserId,
                null,
                null,
                "GOVERNMENT",
                actionCode,
                "GOVERNMENT_SERVICE_COLUMN",
                columnNo,
                "SUCCESS",
                reason
        );
    }

    private record ValidatedColumn(
            String title,
            String summary,
            String accessType,
            String information,
            String externalUrl,
            String jumpNotice,
            String sourceName,
            String responsibleSubject,
            String status,
            int sortOrder
    ) {
    }

    public record ColumnCommand(
            String title,
            String summary,
            String accessType,
            String information,
            String externalUrl,
            String jumpNotice,
            String sourceName,
            String responsibleSubject,
            String status,
            Integer sortOrder
    ) {
        public ColumnCommand withStatus(String nextStatus) {
            return new ColumnCommand(
                    title,
                    summary,
                    accessType,
                    information,
                    externalUrl,
                    jumpNotice,
                    sourceName,
                    responsibleSubject,
                    nextStatus,
                    sortOrder
            );
        }
    }

    public record PublicColumnView(
            String columnNo,
            String title,
            String summary,
            String accessType,
            String information,
            String externalUrl,
            String jumpNotice,
            String sourceName,
            String responsibleSubject,
            int sortOrder,
            boolean handlingAvailable
    ) {
    }

    public record AdminColumnView(
            String columnNo,
            String title,
            String summary,
            String accessType,
            String information,
            String externalUrl,
            String jumpNotice,
            String sourceName,
            String responsibleSubject,
            String status,
            int sortOrder,
            boolean handlingAvailable,
            Long createdBy,
            Long updatedBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }
}
