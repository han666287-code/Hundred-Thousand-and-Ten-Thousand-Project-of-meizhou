package com.yunshangdongshi.automobile.application;

import com.yunshangdongshi.automobile.domain.AutomobileMetricCountRecord;
import com.yunshangdongshi.automobile.persistence.AutomobileReportMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AutomobileReportService {
    public static final String METRIC_VERSION = "GAC_CONVERSION_FACTOR_V1";
    private static final String READ_PERMISSION = AutomobileCatalogService.READ_PERMISSION;

    private final AutomobileReportMapper mapper;
    private final PermissionService permissionService;

    public AutomobileReportService(
            AutomobileReportMapper mapper,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
    }

    public ConversionReportView conversionReport(
            long operatorUserId,
            ReportQuery query
    ) {
        permissionService.requireAccess(
                operatorUserId, READ_PERMISSION, null, null, null
        );
        ValidatedRange range = validate(query);
        long browseCount = mapper.countViews(
                range.from(),
                range.to(),
                range.modelId()
        );
        long consultationCount = mapper.countConsultations(
                range.from(),
                range.to(),
                range.modelId()
        );
        long testDriveRequestCount = mapper.countTestDrives(
                range.from(),
                range.to(),
                range.modelId()
        );

        Map<Long, MetricAccumulator> metrics = new LinkedHashMap<>();
        addMetricCounts(
                metrics,
                mapper.selectViewCounts(range.from(), range.to(), range.modelId()),
                MetricType.BROWSE
        );
        addMetricCounts(
                metrics,
                mapper.selectConsultationCounts(
                        range.from(),
                        range.to(),
                        range.modelId()
                ),
                MetricType.CONSULTATION
        );
        addMetricCounts(
                metrics,
                mapper.selectTestDriveCounts(
                        range.from(),
                        range.to(),
                        range.modelId()
                ),
                MetricType.TEST_DRIVE
        );

        List<ConversionItemView> items = metrics.values().stream()
                .sorted(Comparator.comparing(MetricAccumulator::modelId))
                .map(this::toItem)
                .toList();
        return new ConversionReportView(
                METRIC_VERSION,
                query.fromInclusive(),
                query.toExclusive(),
                range.modelId(),
                new ConversionTotalsView(
                        browseCount,
                        consultationCount,
                        testDriveRequestCount,
                        rate(consultationCount, browseCount),
                        rate(testDriveRequestCount, browseCount),
                        rate(testDriveRequestCount, consultationCount)
                ),
                items,
                Instant.now(),
                definitions(),
                List.of(
                        "automobile_model_view",
                        "automobile_consultation",
                        "automobile_test_drive",
                        "automobile_model"
                )
        );
    }

    public ValidatedRange validate(ReportQuery query) {
        if (query == null || query.fromInclusive() == null
                || query.toExclusive() == null
                || !query.fromInclusive().isBefore(query.toExclusive())) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "统计起止时间必须有效且起始时间早于结束时间"
            );
        }
        Long modelId = query.modelId();
        if (modelId != null && modelId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "车型编号不合法");
        }
        return new ValidatedRange(
                utc(query.fromInclusive()),
                utc(query.toExclusive()),
                modelId
        );
    }

    private void addMetricCounts(
            Map<Long, MetricAccumulator> metrics,
            List<AutomobileMetricCountRecord> rows,
            MetricType type
    ) {
        for (AutomobileMetricCountRecord row : rows) {
            MetricAccumulator accumulator = metrics.computeIfAbsent(
                    row.getModelId(),
                    id -> new MetricAccumulator(
                            id,
                            row.getModelNo(),
                            row.getModelName()
                    )
            );
            switch (type) {
                case BROWSE -> accumulator.browseCount = row.getMetricCount();
                case CONSULTATION -> accumulator.consultationCount = row.getMetricCount();
                case TEST_DRIVE -> accumulator.testDriveRequestCount = row.getMetricCount();
            }
        }
    }

    private ConversionItemView toItem(MetricAccumulator metric) {
        return new ConversionItemView(
                metric.modelId(),
                metric.modelNo,
                metric.modelName,
                metric.browseCount,
                metric.consultationCount,
                metric.testDriveRequestCount,
                rate(metric.consultationCount, metric.browseCount),
                rate(metric.testDriveRequestCount, metric.browseCount),
                rate(metric.testDriveRequestCount, metric.consultationCount)
        );
    }

    private BigDecimal rate(long numerator, long denominator) {
        if (denominator == 0) {
            return null;
        }
        return BigDecimal.valueOf(numerator)
                .divide(
                        BigDecimal.valueOf(denominator),
                        6,
                        RoundingMode.HALF_UP
                );
    }

    private List<MetricDefinitionView> definitions() {
        return List.of(
                new MetricDefinitionView(
                        "browseCount",
                        "统计周期内公开车型详情接口成功访问的原始页面浏览次数，不按用户或设备去重",
                        "automobile_model_view"
                ),
                new MetricDefinitionView(
                        "consultationCount",
                        "统计周期内成功创建的咨询记录数；未关联车型的咨询计入总计但不进入车型明细",
                        "automobile_consultation"
                ),
                new MetricDefinitionView(
                        "testDriveRequestCount",
                        "统计周期内成功创建且状态为 REQUESTED 的试驾意向记录数，不代表预约已确认",
                        "automobile_test_drive"
                )
        );
    }

    private LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private enum MetricType {
        BROWSE,
        CONSULTATION,
        TEST_DRIVE
    }

    private static final class MetricAccumulator {
        private final long modelId;
        private final String modelNo;
        private final String modelName;
        private long browseCount;
        private long consultationCount;
        private long testDriveRequestCount;

        private MetricAccumulator(long modelId, String modelNo, String modelName) {
            this.modelId = modelId;
            this.modelNo = modelNo;
            this.modelName = modelName;
        }

        private long modelId() {
            return modelId;
        }
    }

    public record ReportQuery(
            Instant fromInclusive,
            Instant toExclusive,
            Long modelId
    ) {
    }

    public record ValidatedRange(
            LocalDateTime from,
            LocalDateTime to,
            Long modelId
    ) {
    }

    public record ConversionTotalsView(
            long browseCount,
            long consultationCount,
            long testDriveRequestCount,
            BigDecimal browseToConsultationRate,
            BigDecimal browseToTestDriveRate,
            BigDecimal consultationToTestDriveRate
    ) {
    }

    public record ConversionItemView(
            long modelId,
            String modelNo,
            String modelName,
            long browseCount,
            long consultationCount,
            long testDriveRequestCount,
            BigDecimal browseToConsultationRate,
            BigDecimal browseToTestDriveRate,
            BigDecimal consultationToTestDriveRate
    ) {
    }

    public record MetricDefinitionView(
            String metricCode,
            String definition,
            String sourceTable
    ) {
    }

    public record ConversionReportView(
            String metricVersion,
            Instant fromInclusive,
            Instant toExclusive,
            Long modelId,
            ConversionTotalsView totals,
            List<ConversionItemView> items,
            Instant generatedAt,
            List<MetricDefinitionView> definitions,
            List<String> sourceTables
    ) {
    }
}
