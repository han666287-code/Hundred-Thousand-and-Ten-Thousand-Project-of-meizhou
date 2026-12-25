package com.yunshangdongshi.logistics.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.logistics.domain.LogisticsExceptionRecord;
import com.yunshangdongshi.logistics.domain.LogisticsUrgeRecord;
import com.yunshangdongshi.logistics.persistence.LogisticsOperationsMapper;
import com.yunshangdongshi.logistics.persistence.PackageMapper;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.village.application.VillageOperationalAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class LogisticsService {
    private final PackageMapper mapper;
    private final LogisticsOperationsMapper operationsMapper;
    private final OrderService orderService;
    private final LogisticsGateway gateway;
    private final PermissionService permissionService;
    private final LogisticsUrgePolicy urgePolicy;
    private final TransactionTemplate transactionTemplate;
    private final VillageOperationalAccessService operationalAccess;

    public LogisticsService(
            PackageMapper mapper,
            LogisticsOperationsMapper operationsMapper,
            OrderService orderService,
            LogisticsGateway gateway,
            PermissionService permissionService,
            LogisticsUrgePolicy urgePolicy,
            PlatformTransactionManager transactionManager,
            VillageOperationalAccessService operationalAccess
    ) {
        this.mapper = mapper;
        this.operationsMapper = operationsMapper;
        this.orderService = orderService;
        this.gateway = gateway;
        this.permissionService = permissionService;
        this.urgePolicy = urgePolicy;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.operationalAccess = operationalAccess;
    }

    @Transactional
    public String createPackage(long userId, String orderNo, String carrierCode, String trackingNo) {
        OrderRecord order = orderService.get(orderNo);
        operationalAccess.requireOperate(
                userId, "logistics:manage", order.getVillageId()
        );
        if (carrierCode == null || carrierCode.isBlank() || trackingNo == null || trackingNo.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "承运商或运单号不合法");
        }
        String packageNo = "PKG-" + UUID.randomUUID();
        mapper.insert(packageNo, orderNo, carrierCode, trackingNo);
        orderService.markShipped(orderNo);
        return packageNo;
    }

    public List<PackageView> listPackagesForUser(long userId, String orderNo) {
        orderService.getForUser(userId, orderNo);
        return packageViews(orderNo);
    }

    public List<PackageView> listPackagesForAdmin(long operatorUserId, String orderNo) {
        OrderRecord order = orderService.get(orderNo);
        permissionService.requireAccess(
                operatorUserId, "logistics:manage", null,
                order.getVillageId(), null
        );
        return packageViews(orderNo);
    }

    @Transactional
    public LogisticsGateway.TrackingResult refresh(String packageNo, String carrier, String trackingNo) {
        var result = gateway.query(carrier, trackingNo);
        storeTracking(packageNo, result);
        return result;
    }

    public LogisticsGateway.TrackingResult refreshForAdmin(long operatorUserId, String packageNo) {
        PackageMapper.PackageRecord pkg = mapper.selectByPackageNo(packageNo);
        if (pkg == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        OrderRecord order = orderService.get(pkg.getOrderNo());
        operationalAccess.requireOperate(
                operatorUserId, "logistics:manage", order.getVillageId()
        );
        try {
            var result = gateway.query(pkg.getCarrierCode(), pkg.getTrackingNo());
            transactionTemplate.executeWithoutResult(status -> {
                storeTracking(packageNo, result);
            });
            return result;
        } catch (RuntimeException exception) {
            recordQueryException(pkg, order, operatorUserId, exception.getMessage());
            throw new BusinessException(
                    ErrorCode.CONFLICT, "物流查询失败，已记录异常：" + exception.getMessage()
            );
        }
    }

    @Transactional
    public LogisticsExceptionRecord reportException(
            long operatorUserId,
            String orderNo,
            String packageNo,
            String exceptionType,
            String description
    ) {
        OrderRecord order = orderService.get(orderNo);
        operationalAccess.requireOperate(
                operatorUserId, "logistics:manage", order.getVillageId()
        );
        if (packageNo != null && !packageNo.isBlank()) {
            PackageMapper.PackageRecord pkg = mapper.selectByPackageNo(packageNo);
            if (pkg == null || !orderNo.equals(pkg.getOrderNo())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "包裹不属于当前订单");
            }
        }
        if (exceptionType == null || exceptionType.isBlank() || description == null || description.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "异常类型和说明不能为空");
        }
        LogisticsExceptionRecord record = new LogisticsExceptionRecord();
        record.setExceptionNo("LEX-" + UUID.randomUUID());
        record.setOrderNo(orderNo);
        record.setPackageNo(packageNo == null || packageNo.isBlank() ? null : packageNo.trim());
        record.setVillageId(order.getVillageId());
        record.setExceptionType(truncate(exceptionType.trim(), 64));
        record.setDescription(truncate(description.trim(), 1000));
        record.setReportedBy(operatorUserId);
        operationsMapper.insertException(record);
        return operationsMapper.selectException(record.getExceptionNo());
    }

    public List<LogisticsExceptionRecord> listExceptions(
            long operatorUserId,
            long villageId,
            String status,
            int limit
    ) {
        permissionService.requireAccess(operatorUserId, "logistics:manage", null, villageId, null);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim();
        return operationsMapper.listExceptions(villageId, normalizedStatus, normalizeLimit(limit));
    }

    @Transactional
    public LogisticsExceptionRecord resolveException(
            long operatorUserId,
            String exceptionNo,
            String handlingNote
    ) {
        LogisticsExceptionRecord record = operationsMapper.selectException(exceptionNo);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        operationalAccess.requireOperate(
                operatorUserId, "logistics:manage", record.getVillageId()
        );
        if (handlingNote == null || handlingNote.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "处理说明不能为空");
        }
        if (operationsMapper.resolveException(exceptionNo, operatorUserId, truncate(handlingNote.trim(), 1000)) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "物流异常不存在或已处理");
        }
        return operationsMapper.selectException(exceptionNo);
    }

    @Transactional
    public LogisticsUrgeRecord createUrge(long userId, String orderNo, String packageNo) {
        OrderRecord order = orderService.getForUser(userId, orderNo);
        String logisticsStatus = order.getDeliveryStatus();
        String normalizedPackageNo = null;
        if (packageNo != null && !packageNo.isBlank()) {
            PackageMapper.PackageRecord pkg = mapper.selectByPackageNo(packageNo);
            if (pkg == null || !orderNo.equals(pkg.getOrderNo())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "包裹不属于当前订单");
            }
            normalizedPackageNo = pkg.getPackageNo();
            logisticsStatus = pkg.getStatus();
        }
        urgePolicy.assertAllowed(
                operationsMapper.selectLatestUrgeAt(userId, orderNo),
                LocalDateTime.now(ZoneOffset.UTC)
        );
        LogisticsUrgeRecord urge = new LogisticsUrgeRecord();
        urge.setUrgeNo("URG-" + UUID.randomUUID());
        urge.setOrderNo(orderNo);
        urge.setPackageNo(normalizedPackageNo);
        urge.setVillageId(order.getVillageId());
        urge.setUserId(userId);
        urge.setLogisticsStatus(logisticsStatus);
        operationsMapper.insertUrge(urge);
        return operationsMapper.selectUrge(urge.getUrgeNo());
    }

    public List<LogisticsUrgeRecord> listUrges(
            long operatorUserId,
            long villageId,
            String status,
            int limit
    ) {
        permissionService.requireAccess(operatorUserId, "logistics:manage", null, villageId, null);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim();
        return operationsMapper.listUrges(villageId, normalizedStatus, normalizeLimit(limit));
    }

    @Transactional
    public LogisticsUrgeRecord handleUrge(long operatorUserId, String urgeNo, String handlingNote) {
        LogisticsUrgeRecord urge = operationsMapper.selectUrge(urgeNo);
        if (urge == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        operationalAccess.requireOperate(
                operatorUserId, "logistics:manage", urge.getVillageId()
        );
        if (handlingNote == null || handlingNote.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "处理说明不能为空");
        }
        if (operationsMapper.handleUrge(urgeNo, operatorUserId, truncate(handlingNote.trim(), 1000)) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "催件记录不存在或已处理");
        }
        return operationsMapper.selectUrge(urgeNo);
    }

    private void recordQueryException(
            PackageMapper.PackageRecord pkg,
            OrderRecord order,
            long operatorUserId,
            String message
    ) {
        transactionTemplate.executeWithoutResult(status -> {
            if (operationsMapper.countOpenException(pkg.getPackageNo(), "TRACKING_QUERY_FAILED") > 0) {
                return;
            }
            LogisticsExceptionRecord record = new LogisticsExceptionRecord();
            record.setExceptionNo("LEX-" + UUID.randomUUID());
            record.setOrderNo(order.getOrderNo());
            record.setPackageNo(pkg.getPackageNo());
            record.setVillageId(order.getVillageId());
            record.setExceptionType("TRACKING_QUERY_FAILED");
            record.setDescription(truncate(message == null ? "物流查询失败" : message, 1000));
            record.setReportedBy(operatorUserId);
            operationsMapper.insertException(record);
        });
    }

    private List<PackageView> packageViews(String orderNo) {
        return mapper.selectByOrderNo(orderNo).stream()
                .map(pkg -> new PackageView(
                        pkg.getPackageNo(),
                        pkg.getOrderNo(),
                        pkg.getCarrierCode(),
                        pkg.getTrackingNo(),
                        pkg.getStatus(),
                        mapper.selectTracking(pkg.getPackageNo()).stream()
                                .map(tracking -> new TrackingView(
                                        tracking.getTrackingStatus(),
                                        tracking.getTrackingSummary(),
                                        tracking.getQueriedAt()
                                ))
                                .toList()
                ))
                .toList();
    }

    private void storeTracking(String packageNo, LogisticsGateway.TrackingResult result) {
        String digest = trackingDigest(result.status(), result.summary());
        mapper.tracking(packageNo, result.status(), result.summary(), digest);
        mapper.updateStatus(packageNo, result.status());
    }

    private String trackingDigest(String status, String summary) {
        try {
            String value = (status == null ? "" : status)
                    + "\n" + (summary == null ? "" : summary);
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(value.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private int normalizeLimit(int limit) {
        return Math.min(Math.max(limit, 1), 200);
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public record PackageView(
            String packageNo,
            String orderNo,
            String carrierCode,
            String trackingNo,
            String status,
            List<TrackingView> tracking
    ) {
    }

    public record TrackingView(String status, String summary, LocalDateTime queriedAt) {
    }
}

