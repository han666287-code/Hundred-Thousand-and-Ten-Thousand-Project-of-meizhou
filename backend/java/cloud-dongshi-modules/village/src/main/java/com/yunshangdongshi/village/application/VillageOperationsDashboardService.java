package com.yunshangdongshi.village.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.village.domain.VillageOperationsMetrics;
import com.yunshangdongshi.village.domain.VillageRecord;
import com.yunshangdongshi.village.persistence.VillageMapper;
import com.yunshangdongshi.village.persistence.VillageOperationsMapper;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class VillageOperationsDashboardService {
    private final VillageOperationsMapper mapper;
    private final VillageMapper villageMapper;
    private final VillageOperationalAccessService accessService;
    private final Clock clock;

    public VillageOperationsDashboardService(
            VillageOperationsMapper mapper,
            VillageMapper villageMapper,
            VillageOperationalAccessService accessService,
            Clock clock
    ) {
        this.mapper = mapper;
        this.villageMapper = villageMapper;
        this.accessService = accessService;
        this.clock = clock;
    }

    public OperationsDashboardView dashboard(
            long operatorUserId,
            long villageId,
            Instant fromInclusive,
            Instant toExclusive
    ) {
        if (villageId <= 0 || fromInclusive == null || toExclusive == null
                || !fromInclusive.isBefore(toExclusive)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "经营看板查询参数不合法"
            );
        }
        VillageRecord village = villageMapper.selectById(villageId);
        if (village == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String accessMode;
        if (accessService.canOperate(
                operatorUserId, "village:operations:read", villageId
        )) {
            accessMode = "OPERATIONS";
        } else if (accessService.canSupervise(operatorUserId, villageId)) {
            accessMode = "SUPERVISION";
        } else {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        LocalDateTime now = LocalDateTime.now(
                clock.withZone(ZoneOffset.UTC)
        );
        VillageOperationsMetrics metrics = mapper.selectMetrics(
                villageId,
                LocalDateTime.ofInstant(fromInclusive, ZoneOffset.UTC),
                LocalDateTime.ofInstant(toExclusive, ZoneOffset.UTC),
                now
        );
        return new OperationsDashboardView(
                village,
                fromInclusive,
                toExclusive,
                now,
                accessMode,
                metrics
        );
    }

    public record OperationsDashboardView(
            VillageRecord village,
            Instant fromInclusive,
            Instant toExclusive,
            LocalDateTime generatedAt,
            String accessMode,
            VillageOperationsMetrics metrics
    ) {
    }
}
