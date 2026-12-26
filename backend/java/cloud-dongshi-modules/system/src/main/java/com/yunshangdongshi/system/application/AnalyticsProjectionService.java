package com.yunshangdongshi.system.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.AnalyticsProjectionRecord;
import com.yunshangdongshi.system.domain.AnalyticsSummaryRecord;
import com.yunshangdongshi.system.domain.MetricAggregateRecord;
import com.yunshangdongshi.system.domain.MetricDefinitionRecord;
import com.yunshangdongshi.system.persistence.AnalyticsProjectionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AnalyticsProjectionService {
    public static final String METRIC_VERSION = "CORE_FACT_V1";
    public static final String READ_PERMISSION = "analytics:read";
    public static final String AUTOMOBILE_READ_PERMISSION =
            "analytics:automobile:read";
    public static final String REBUILD_PERMISSION = "analytics:rebuild";

    private static final Set<String> SCOPE_TYPES = Set.of(
            "VILLAGE", "GAC", "PLATFORM"
    );

    private final AnalyticsProjectionMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public AnalyticsProjectionService(
            AnalyticsProjectionMapper mapper,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    public List<MetricDefinitionView> definitions(
            long operatorUserId,
            String domain
    ) {
        AccessContext access = requireAccess(operatorUserId);
        List<MetricDefinitionRecord> all =
                mapper.selectActiveDefinitions(METRIC_VERSION);
        List<MetricDefinitionRecord> accessible = all.stream()
                .filter(definition -> definitionAccessible(definition, access))
                .toList();
        String normalizedDomain = optionalDomain(domain);
        if (normalizedDomain != null) {
            requireDomainExists(all, normalizedDomain);
            accessible = accessible.stream()
                    .filter(definition ->
                            normalizedDomain.equals(definition.getDomainCode()))
                    .toList();
            if (accessible.isEmpty()) {
                throw new BusinessException(ErrorCode.FORBIDDEN);
            }
        }
        return accessible.stream().map(this::toDefinitionView).toList();
    }

    public ProjectionRowPageView rows(
            long operatorUserId,
            LocalDate fromDate,
            LocalDate toDateExclusive,
            String domain,
            String metricCode,
            Long villageId,
            int page,
            int pageSize
    ) {
        ResolvedQuery query = resolveQuery(
                operatorUserId,
                fromDate,
                toDateExclusive,
                domain,
                metricCode,
                villageId
        );
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countProjectionRows(
                METRIC_VERSION,
                query.fromDate(),
                query.toDateExclusive(),
                query.metricCodes(),
                query.domainCode(),
                query.villageId(),
                query.includeVillage(),
                query.allVillages(),
                query.allowedVillageIds(),
                query.includePlatform(),
                query.includeGac()
        );
        Map<String, MetricDefinitionRecord> definitions =
                definitionMap(query.definitions());
        List<ProjectionRowView> items = mapper.selectProjectionRows(
                METRIC_VERSION,
                query.fromDate(),
                query.toDateExclusive(),
                query.metricCodes(),
                query.domainCode(),
                query.villageId(),
                query.includeVillage(),
                query.allVillages(),
                query.allowedVillageIds(),
                query.includePlatform(),
                query.includeGac(),
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(row -> toRowView(
                row,
                definitions.get(row.getMetricCode())
        )).toList();
        return new ProjectionRowPageView(
                METRIC_VERSION,
                query.fromDate(),
                query.toDateExclusive(),
                now(),
                total,
                safePage,
                safeSize,
                items
        );
    }

    public ProjectionSummaryPageView summary(
            long operatorUserId,
            LocalDate fromDate,
            LocalDate toDateExclusive,
            String domain,
            String metricCode,
            Long villageId,
            int page,
            int pageSize
    ) {
        ResolvedQuery query = resolveQuery(
                operatorUserId,
                fromDate,
                toDateExclusive,
                domain,
                metricCode,
                villageId
        );
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countProjectionSummary(
                METRIC_VERSION,
                query.fromDate(),
                query.toDateExclusive(),
                query.metricCodes(),
                query.domainCode(),
                query.villageId(),
                query.includeVillage(),
                query.allVillages(),
                query.allowedVillageIds(),
                query.includePlatform(),
                query.includeGac()
        );
        Map<String, MetricDefinitionRecord> definitions =
                definitionMap(query.definitions());
        List<ProjectionSeriesView> items = mapper.selectProjectionSummary(
                METRIC_VERSION,
                query.fromDate(),
                query.toDateExclusive(),
                query.metricCodes(),
                query.domainCode(),
                query.villageId(),
                query.includeVillage(),
                query.allVillages(),
                query.allowedVillageIds(),
                query.includePlatform(),
                query.includeGac(),
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(row -> toSeriesView(
                row,
                definitions.get(row.getMetricCode())
        )).toList();
        return new ProjectionSummaryPageView(
                METRIC_VERSION,
                query.fromDate(),
                query.toDateExclusive(),
                now(),
                total,
                safePage,
                safeSize,
                items
        );
    }

    @Transactional
    public RebuildResultView rebuild(
            long operatorUserId,
            LocalDate fromDate,
            LocalDate toDateExclusive
    ) {
        validateRange(fromDate, toDateExclusive);
        permissionService.requireAccess(
                operatorUserId,
                REBUILD_PERMISSION,
                null,
                null,
                null
        );
        if (mapper.lockDefinitions(METRIC_VERSION).isEmpty()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "统计指标口径尚未初始化"
            );
        }
        List<MetricDefinitionRecord> definitions =
                mapper.selectActiveDefinitions(METRIC_VERSION);
        Map<String, MetricDefinitionRecord> definitionMap =
                definitionMap(definitions);
        if (definitionMap.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "统计指标口径不可用"
            );
        }
        LocalDateTime rebuiltAt = now();
        mapper.deleteProjectionRange(
                METRIC_VERSION,
                fromDate,
                toDateExclusive
        );
        List<MetricAggregateRecord> aggregates = loadAggregates(
                fromDate,
                toDateExclusive
        );
        Set<String> projectionKeys = new LinkedHashSet<>();
        Set<String> sourceTables = new LinkedHashSet<>();
        int rowsWritten = 0;
        for (MetricAggregateRecord aggregate : aggregates) {
            MetricDefinitionRecord definition =
                    definitionMap.get(aggregate.getMetricCode());
            if (definition == null) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "统计来源包含未登记指标：" + aggregate.getMetricCode()
                );
            }
            AnalyticsProjectionRecord projection = projection(
                    aggregate,
                    definition,
                    operatorUserId,
                    fromDate,
                    toDateExclusive,
                    rebuiltAt
            );
            String key = projection.getMetricCode()
                    + "|" + projection.getScopeType()
                    + "|" + projection.getScopeId()
                    + "|" + projection.getBusinessDate();
            if (!projectionKeys.add(key)) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "同一统计投影键出现重复来源聚合"
                );
            }
            mapper.insertProjection(projection);
            rowsWritten++;
            sourceTables.add(definition.getSourceTables());
        }
        String reason = "metricVersion=" + METRIC_VERSION
                + ";fromDate=" + fromDate
                + ";toDateExclusive=" + toDateExclusive
                + ";rows=" + rowsWritten
                + ";sources=" + String.join(",", sourceTables);
        auditService.record(
                operatorUserId,
                null,
                null,
                "ANALYTICS",
                "REBUILD_ANALYTICS_PROJECTION",
                "ANALYTICS_PROJECTION",
                METRIC_VERSION,
                "SUCCESS",
                truncate(reason, 500)
        );
        return new RebuildResultView(
                METRIC_VERSION,
                fromDate,
                toDateExclusive,
                rowsWritten,
                rebuiltAt,
                List.copyOf(sourceTables)
        );
    }

    private ResolvedQuery resolveQuery(
            long operatorUserId,
            LocalDate fromDate,
            LocalDate toDateExclusive,
            String domain,
            String metricCode,
            Long villageId
    ) {
        validateRange(fromDate, toDateExclusive);
        Long normalizedVillageId = positiveIdOrNull(
                villageId,
                "村庄编号不合法"
        );
        AccessContext access = requireAccess(operatorUserId);
        List<MetricDefinitionRecord> all =
                mapper.selectActiveDefinitions(METRIC_VERSION);
        List<MetricDefinitionRecord> selected = all.stream()
                .filter(definition -> definitionAccessible(definition, access))
                .toList();
        String normalizedDomain = optionalDomain(domain);
        if (normalizedDomain != null) {
            requireDomainExists(all, normalizedDomain);
            selected = selected.stream()
                    .filter(definition ->
                            normalizedDomain.equals(definition.getDomainCode()))
                    .toList();
        }
        String normalizedMetric = optionalText(metricCode, "指标编码", 64);
        if (normalizedMetric != null) {
            normalizedMetric = normalizedMetric.toUpperCase(Locale.ROOT);
            MetricDefinitionRecord exact = findDefinition(
                    all,
                    normalizedMetric
            );
            if (exact == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND);
            }
            if (!definitionAccessible(exact, access)) {
                throw new BusinessException(ErrorCode.FORBIDDEN);
            }
            if (normalizedDomain != null
                    && !normalizedDomain.equals(exact.getDomainCode())) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "指标不属于所选领域"
                );
            }
            selected = List.of(exact);
        }
        if (selected.isEmpty()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (normalizedVillageId != null) {
            if (!access.operational()) {
                throw new BusinessException(ErrorCode.FORBIDDEN);
            }
            requireVillageAccess(access.villageScope(), normalizedVillageId);
            selected = selected.stream()
                    .filter(definition ->
                            "VILLAGE".equals(definition.getScopeType()))
                    .toList();
            if (selected.isEmpty()) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "所选指标不支持村庄范围"
                );
            }
            return new ResolvedQuery(
                    fromDate,
                    toDateExclusive,
                    normalizedDomain,
                    normalizedVillageId,
                    selected.stream()
                            .map(MetricDefinitionRecord::getMetricCode)
                            .toList(),
                    selected,
                    true,
                    false,
                    List.of(normalizedVillageId),
                    false,
                    false
            );
        }
        boolean includeVillage = selected.stream().anyMatch(definition ->
                "VILLAGE".equals(definition.getScopeType()));
        boolean includePlatform = selected.stream().anyMatch(definition ->
                "PLATFORM".equals(definition.getScopeType()));
        boolean includeGac = selected.stream().anyMatch(definition ->
                "GAC".equals(definition.getScopeType()));
        if (!includeVillage && !includePlatform && !includeGac) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        boolean allVillages = includeVillage
                && access.villageScope().allVillages();
        List<Long> allowedVillageIds = includeVillage && !allVillages
                ? access.villageScope().allowedVillageIds()
                : List.of();
        return new ResolvedQuery(
                fromDate,
                toDateExclusive,
                normalizedDomain,
                null,
                selected.stream()
                        .map(MetricDefinitionRecord::getMetricCode)
                        .toList(),
                selected,
                includeVillage,
                allVillages,
                allowedVillageIds,
                includePlatform,
                includeGac
        );
    }

    private List<MetricAggregateRecord> loadAggregates(
            LocalDate fromDate,
            LocalDate toDateExclusive
    ) {
        LocalDateTime fromInclusive = fromDate.atStartOfDay();
        LocalDateTime toExclusive = toDateExclusive.atStartOfDay();
        List<MetricAggregateRecord> rows = new ArrayList<>();
        rows.addAll(mapper.selectOrderCreatedCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectOrderPayableAmounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectPaymentSuccessTransactionCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectPaymentSuccessTransactionAmounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectShipmentCreatedCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectAutomobileViewCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectAutomobileConsultationCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectAutomobileTestDriveCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectBusinessMessageCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectAnnouncementPublishedCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectShareVisitCounts(
                fromInclusive, toExclusive
        ));
        rows.addAll(mapper.selectShareOrderAttributionCounts(
                fromInclusive, toExclusive
        ));
        return rows;
    }

    private AnalyticsProjectionRecord projection(
            MetricAggregateRecord aggregate,
            MetricDefinitionRecord definition,
            long operatorUserId,
            LocalDate fromDate,
            LocalDate toDateExclusive,
            LocalDateTime rebuiltAt
    ) {
        String scopeType = aggregate.getScopeType();
        if (!SCOPE_TYPES.contains(scopeType)
                || !definition.getScopeType().equals(scopeType)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "统计来源范围与指标口径不一致"
            );
        }
        long scopeId = "VILLAGE".equals(scopeType)
                ? positiveId(aggregate.getScopeId(), "统计村庄编号不合法")
                : 0L;
        LocalDate businessDate = aggregate.getBusinessDate();
        if (businessDate == null
                || businessDate.isBefore(fromDate)
                || !businessDate.isBefore(toDateExclusive)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "统计来源业务日超出重建范围"
            );
        }
        BigDecimal metricValue = aggregate.getMetricValue();
        long sampleCount = aggregate.getSampleCount() == null
                ? 0L : aggregate.getSampleCount();
        if (metricValue == null
                || metricValue.signum() < 0
                || sampleCount < 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "统计来源聚合值不合法"
            );
        }
        AnalyticsProjectionRecord projection =
                new AnalyticsProjectionRecord();
        projection.setMetricCode(definition.getMetricCode());
        projection.setMetricVersion(definition.getMetricVersion());
        projection.setDomainCode(definition.getDomainCode());
        projection.setScopeType(scopeType);
        projection.setScopeId(scopeId);
        projection.setBusinessDate(businessDate);
        projection.setMetricValue(metricValue);
        projection.setSampleCount(sampleCount);
        projection.setSourceMaxId(aggregate.getSourceMaxId());
        projection.setSourceDigest(digest(
                projection,
                aggregate.getSourceMaxId()
        ));
        projection.setRebuiltBy(operatorUserId);
        projection.setRebuiltAt(rebuiltAt);
        return projection;
    }

    private AccessContext requireAccess(long operatorUserId) {
        if (operatorUserId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户编号不合法");
        }
        List<String> permissions =
                permissionService.permissionCodes(operatorUserId);
        boolean operational = permissions.contains(READ_PERMISSION);
        boolean automobile = permissions.contains(
                AUTOMOBILE_READ_PERMISSION
        );
        if (!operational && !automobile) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        PermissionService.VillageAccessScope villageScope = operational
                ? permissionService.villageAccessScope(
                        operatorUserId,
                        READ_PERMISSION
                )
                : new PermissionService.VillageAccessScope(
                        false,
                        List.of(),
                        List.of()
                );
        boolean platformScope = operational
                && permissionService.canAccess(
                        operatorUserId,
                        READ_PERMISSION,
                        null,
                        null,
                        null
                );
        return new AccessContext(
                permissions,
                operational,
                automobile,
                villageScope,
                platformScope
        );
    }

    private boolean definitionAccessible(
            MetricDefinitionRecord definition,
            AccessContext access
    ) {
        if (!access.permissions().contains(
                definition.getRequiredPermission()
        )) {
            return false;
        }
        return switch (definition.getScopeType()) {
            case "VILLAGE" ->
                    access.villageScope().allVillages()
                            || !access.villageScope()
                            .allowedVillageIds()
                            .isEmpty();
            case "PLATFORM" -> access.platformScope();
            case "GAC" -> access.automobile();
            default -> false;
        };
    }

    private void requireVillageAccess(
            PermissionService.VillageAccessScope scope,
            long villageId
    ) {
        if (scope.deniedVillageIds().contains(villageId)
                || (!scope.allVillages()
                && !scope.allowedVillageIds().contains(villageId))) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireDomainExists(
            List<MetricDefinitionRecord> definitions,
            String domainCode
    ) {
        if (definitions.stream().noneMatch(definition ->
                domainCode.equals(definition.getDomainCode()))) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "统计领域不合法"
            );
        }
    }

    private MetricDefinitionRecord findDefinition(
            List<MetricDefinitionRecord> definitions,
            String metricCode
    ) {
        return definitions.stream()
                .filter(definition ->
                        metricCode.equals(definition.getMetricCode()))
                .findFirst()
                .orElse(null);
    }

    private String optionalDomain(String value) {
        String normalized = optionalText(value, "统计领域", 32);
        return normalized == null
                ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private String optionalText(
            String value,
            String fieldName,
            int maxLength
    ) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    fieldName + "过长"
            );
        }
        return normalized;
    }

    private void validateRange(
            LocalDate fromDate,
            LocalDate toDateExclusive
    ) {
        if (fromDate == null
                || toDateExclusive == null
                || !fromDate.isBefore(toDateExclusive)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "统计开始日期必须早于结束日期"
            );
        }
    }

    private Long positiveIdOrNull(Long value, String message) {
        if (value == null) {
            return null;
        }
        if (value <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

    private long positiveId(Long value, String message) {
        if (value == null || value <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

    private Map<String, MetricDefinitionRecord> definitionMap(
            List<MetricDefinitionRecord> definitions
    ) {
        Map<String, MetricDefinitionRecord> map = new LinkedHashMap<>();
        for (MetricDefinitionRecord definition : definitions) {
            map.put(definition.getMetricCode(), definition);
        }
        return map;
    }

    private MetricDefinitionView toDefinitionView(
            MetricDefinitionRecord definition
    ) {
        return new MetricDefinitionView(
                definition.getMetricCode(),
                definition.getMetricVersion(),
                definition.getMetricName(),
                definition.getDomainCode(),
                definition.getScopeType(),
                definition.getAggregationType(),
                definition.getRequiredPermission(),
                definition.getUnit(),
                definition.getSourceTables(),
                definition.getDefinitionText()
        );
    }

    private ProjectionRowView toRowView(
            AnalyticsProjectionRecord row,
            MetricDefinitionRecord definition
    ) {
        if (definition == null) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "统计投影缺少指标口径"
            );
        }
        return new ProjectionRowView(
                row.getMetricCode(),
                definition.getMetricName(),
                row.getMetricVersion(),
                row.getDomainCode(),
                definition.getAggregationType(),
                definition.getUnit(),
                definition.getSourceTables(),
                row.getScopeType(),
                row.getScopeId(),
                row.getBusinessDate(),
                row.getMetricValue(),
                row.getSampleCount(),
                row.getSourceMaxId(),
                row.getSourceDigest(),
                row.getRebuiltAt()
        );
    }

    private ProjectionSeriesView toSeriesView(
            AnalyticsSummaryRecord row,
            MetricDefinitionRecord definition
    ) {
        if (definition == null) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "统计汇总缺少指标口径"
            );
        }
        return new ProjectionSeriesView(
                row.getMetricCode(),
                definition.getMetricName(),
                row.getMetricVersion(),
                row.getDomainCode(),
                definition.getAggregationType(),
                definition.getUnit(),
                definition.getSourceTables(),
                row.getScopeType(),
                row.getScopeId(),
                row.getMetricValue(),
                row.getSampleCount(),
                row.getDayCount()
        );
    }

    private String digest(
            AnalyticsProjectionRecord projection,
            Long sourceMaxId
    ) {
        String canonical = String.join("|",
                projection.getMetricCode(),
                projection.getMetricVersion(),
                projection.getDomainCode(),
                projection.getScopeType(),
                String.valueOf(projection.getScopeId()),
                projection.getBusinessDate().toString(),
                projection.getMetricValue()
                        .stripTrailingZeros()
                        .toPlainString(),
                String.valueOf(projection.getSampleCount()),
                sourceMaxId == null ? "NULL" : sourceMaxId.toString()
        );
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(canonical.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength
                ? value : value.substring(0, maxLength);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    public record MetricDefinitionView(
            String metricCode,
            String metricVersion,
            String metricName,
            String domainCode,
            String scopeType,
            String aggregationType,
            String requiredPermission,
            String unit,
            String sourceTables,
            String definitionText
    ) {
    }

    public record ProjectionRowView(
            String metricCode,
            String metricName,
            String metricVersion,
            String domainCode,
            String aggregationType,
            String unit,
            String sourceTables,
            String scopeType,
            Long scopeId,
            LocalDate businessDate,
            BigDecimal metricValue,
            long sampleCount,
            Long sourceMaxId,
            String sourceDigest,
            LocalDateTime rebuiltAt
    ) {
    }

    public record ProjectionRowPageView(
            String metricVersion,
            LocalDate fromDate,
            LocalDate toDateExclusive,
            LocalDateTime generatedAt,
            long total,
            int page,
            int pageSize,
            List<ProjectionRowView> items
    ) {
    }

    public record ProjectionSeriesView(
            String metricCode,
            String metricName,
            String metricVersion,
            String domainCode,
            String aggregationType,
            String unit,
            String sourceTables,
            String scopeType,
            Long scopeId,
            BigDecimal metricValue,
            long sampleCount,
            long dayCount
    ) {
    }

    public record ProjectionSummaryPageView(
            String metricVersion,
            LocalDate fromDate,
            LocalDate toDateExclusive,
            LocalDateTime generatedAt,
            long total,
            int page,
            int pageSize,
            List<ProjectionSeriesView> items
    ) {
    }

    public record RebuildResultView(
            String metricVersion,
            LocalDate fromDate,
            LocalDate toDateExclusive,
            int rowsWritten,
            LocalDateTime rebuiltAt,
            List<String> sourceTables
    ) {
    }

    private record AccessContext(
            List<String> permissions,
            boolean operational,
            boolean automobile,
            PermissionService.VillageAccessScope villageScope,
            boolean platformScope
    ) {
    }

    private record ResolvedQuery(
            LocalDate fromDate,
            LocalDate toDateExclusive,
            String domainCode,
            Long villageId,
            List<String> metricCodes,
            List<MetricDefinitionRecord> definitions,
            boolean includeVillage,
            boolean allVillages,
            List<Long> allowedVillageIds,
            boolean includePlatform,
            boolean includeGac
    ) {
    }
}
