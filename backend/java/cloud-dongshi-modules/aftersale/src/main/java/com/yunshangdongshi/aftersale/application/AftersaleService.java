package com.yunshangdongshi.aftersale.application;

import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import com.yunshangdongshi.aftersale.persistence.AftersaleMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.payment.application.PaymentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

@Service
public class AftersaleService {
    private static final Set<String> TYPES = Set.of("RETURN_REFUND", "EXCHANGE", "REISSUE", "COMPENSATION");
    private final AftersaleMapper mapper;
    private final OrderService orderService;
    private final PaymentService paymentService;

    public AftersaleService(AftersaleMapper mapper, OrderService orderService, PaymentService paymentService) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.paymentService = paymentService;
    }

    @Transactional
    public AftersaleRecord create(long userId, String orderNo, long orderItemId, String type, String reason) {
        OrderRecord order = orderService.get(orderNo);
        if (order.getUserId() != userId || !TYPES.contains(type) || reason == null || reason.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "售后申请不合法");
        }
        AftersaleRecord record = new AftersaleRecord();
        record.setAftersaleNo("AFT-" + UUID.randomUUID());
        record.setOrderNo(orderNo);
        record.setOrderItemId(orderItemId);
        record.setVillageId(order.getVillageId());
        record.setUserId(userId);
        record.setAftersaleType(type);
        record.setReason(reason);
        record.setStatus("PENDING");
        mapper.insert(record);
        return record;
    }

    @Transactional
    public void processRefund(String aftersaleNo, BigDecimal amount, String idempotencyKey) {
        AftersaleRecord record = mapper.select(aftersaleNo);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        paymentService.refund(record.getOrderNo(), amount, idempotencyKey);
        mapper.updateStatus(aftersaleNo, "COMPLETED");
    }
}
