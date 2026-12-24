package com.yunshangdongshi.logistics.application;

import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.logistics.persistence.PackageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class LogisticsService {
    private final PackageMapper mapper;
    private final OrderService orderService;
    private final LogisticsGateway gateway;

    public LogisticsService(PackageMapper mapper, OrderService orderService, LogisticsGateway gateway) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.gateway = gateway;
    }

    public String createPackage(String orderNo, String carrierCode, String trackingNo) {
        orderService.get(orderNo);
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
