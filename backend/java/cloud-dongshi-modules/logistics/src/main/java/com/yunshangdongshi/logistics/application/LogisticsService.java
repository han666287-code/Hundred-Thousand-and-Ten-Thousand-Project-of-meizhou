package com.yunshangdongshi.logistics.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.logistics.persistence.PackageMapper;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class LogisticsService {
    private final PackageMapper mapper;
    private final OrderService orderService;
    private final LogisticsGateway gateway;
    private final PermissionService permissionService;

    public LogisticsService(
            PackageMapper mapper,
            OrderService orderService,
            LogisticsGateway gateway,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.gateway = gateway;
        this.permissionService = permissionService;
    }

    public String createPackage(long userId, String orderNo, String carrierCode, String trackingNo) {
        OrderRecord order = orderService.get(orderNo);
        permissionService.requireAccess(userId, "logistics:manage", null, order.getVillageId(), null);
        if (carrierCode == null || carrierCode.isBlank() || trackingNo == null || trackingNo.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "承运商或运单号不合法");
        }
        String packageNo = "PKG-" + UUID.randomUUID();
        mapper.insert(packageNo, orderNo, carrierCode, trackingNo);
        return packageNo;
    }

    @Transactional
    public LogisticsGateway.TrackingResult refresh(String packageNo, String carrier, String trackingNo) {
        var result = gateway.query(carrier, trackingNo);
        mapper.tracking(packageNo, result.status(), result.summary());
        mapper.updateStatus(packageNo, result.status());
        return result;
    }
}
