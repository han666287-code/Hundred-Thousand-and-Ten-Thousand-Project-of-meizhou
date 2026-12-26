package com.yunshangdongshi.system.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.SubscriptionDeliveryRecord;
import com.yunshangdongshi.system.domain.UserMessageRecord;
import com.yunshangdongshi.system.persistence.SubscriptionDeliveryMapper;
import com.yunshangdongshi.task.application.AsyncTaskService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class SubscriptionMessageDeliveryService {
    public static final String TASK_TYPE = "SUBSCRIPTION_MESSAGE_SEND";
    public static final String READ_PERMISSION = "message:admin:read";
    public static final String RETRY_PERMISSION = "message:admin:delivery:retry";
    private static final Set<String> STATUSES = Set.of(
            "PENDING", "RETRY_WAIT", "SENT", "FAILED"
    );

    private final SubscriptionDeliveryMapper mapper;
    private final SubscriptionMessageGateway gateway;
    private final AsyncTaskService taskService;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final int maxAttempts;

    public SubscriptionMessageDeliveryService(
            SubscriptionDeliveryMapper mapper,
            SubscriptionMessageGateway gateway,
            AsyncTaskService taskService,
            PermissionService permissionService,
            AuditService auditService,
            ObjectMapper objectMapper,
            @Value("${app.notification.subscription-max-attempts:3}")
            int maxAttempts
    ) {
        this.mapper = mapper;
        this.gateway = gateway;
        this.taskService = taskService;
        this.permissionService = permissionService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.maxAttempts = Math.min(Math.max(maxAttempts, 1), 20);
    }

    @Transactional
    public SubscriptionDeliveryRecord createForMessage(
            UserMessageRecord message,
            String templateCode,
            String pagePath
    ) {
        SubscriptionDeliveryRecord delivery = new SubscriptionDeliveryRecord();
        delivery.setDeliveryNo("SUB-" + UUID.randomUUID());
        delivery.setMessageId(message.getId());
        delivery.setUserId(message.getUserId());
        delivery.setChannel("WECHAT_SUBSCRIPTION");
        delivery.setTemplateCode(templateCode == null ? "" : templateCode);
        delivery.setPagePath(pagePath);
        delivery.setMaxAttempts(maxAttempts);
        delivery.setRetrySequence(0);
        delivery.setCreatedAt(now());
        if (templateCode == null || templateCode.isBlank()) {
            delivery.setStatus("FAILED");
            delivery.setLastErrorCode("TEMPLATE_NOT_CONFIGURED");
            delivery.setLastError("订阅消息模板编码未配置");
            mapper.insert(delivery);
            return mapper.selectByNo(delivery.getDeliveryNo());
        }
        delivery.setStatus("PENDING");
        mapper.insert(delivery);
        enqueueTask(delivery);
        return mapper.selectByNo(delivery.getDeliveryNo());
    }

    public SubscriptionDeliveryRecord attemptDelivery(
            String deliveryNo,
            boolean finalAttempt
    ) {
        SubscriptionDeliveryRecord delivery = requireDelivery(deliveryNo);
        if ("SENT".equals(delivery.getStatus())) {
            return delivery;
        }
        try {
            gateway.send(new SubscriptionMessageGateway.DeliveryRequest(
                    delivery.getUserId(),
                    delivery.getTemplateCode(),
                    delivery.getPagePath(),
                    delivery.getBusinessType(),
                    delivery.getBusinessNo(),
                    delivery.getMessageTitle()
            ));
            LocalDateTime sentAt = now();
            if (mapper.markSent(deliveryNo, sentAt) != 1) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "订阅消息投递状态已变化"
                );
            }
            return mapper.selectByNo(deliveryNo);
        } catch (SubscriptionDeliveryException exception) {
            String status = exception.retryable() && !finalAttempt
                    ? "RETRY_WAIT"
                    : "FAILED";
            mapper.markFailed(
                    deliveryNo,
                    status,
                    exception.errorCode(),
                    limited(exception.getMessage(), 500),
                    now()
            );
            throw exception;
        }
    }

    @Transactional
    public SubscriptionDeliveryRecord retryManually(
            long operatorUserId,
            String deliveryNo
    ) {
        permissionService.requireAccess(
                operatorUserId,
                RETRY_PERMISSION,
                null,
                null,
                null
        );
        SubscriptionDeliveryRecord existing = requireDelivery(
                requiredText(deliveryNo, "投递编号", 64)
        );
        if (!"FAILED".equals(existing.getStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "只有已失败投递可以人工重试"
            );
        }
        if (mapper.prepareManualRetry(existing.getDeliveryNo(), now()) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "订阅消息投递状态已变化"
            );
        }
        SubscriptionDeliveryRecord pending = requireDelivery(
                existing.getDeliveryNo()
        );
        enqueueTask(pending);
        auditService.record(
                operatorUserId,
                null,
                null,
                "SYSTEM",
                "RETRY_SUBSCRIPTION_DELIVERY",
                "SUBSCRIPTION_DELIVERY",
                pending.getDeliveryNo(),
                "SUCCESS",
                "retrySequence=" + pending.getRetrySequence()
        );
        return pending;
    }

    public DeliveryPage listDeliveries(
            long operatorUserId,
            String status,
            int page,
            int pageSize
    ) {
        requireRead(operatorUserId);
        String normalizedStatus = normalizeStatus(status);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countAdmin(normalizedStatus);
        List<DeliveryView> items = mapper.selectAdmin(
                normalizedStatus,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toView).toList();
        return new DeliveryPage(total, safePage, safeSize, items);
    }

    public ChannelStatusView channelStatus(long operatorUserId) {
        requireRead(operatorUserId);
        return new ChannelStatusView(
                "WECHAT_SUBSCRIPTION",
                gateway.provider(),
                gateway.productionEnabled(),
                "disabled".equals(gateway.provider())
                        ? "DISABLED"
                        : "CONFIGURED_TEST_ONLY",
                "微信订阅消息模板、业务域名和正式凭据未确认；"
                        + "沙箱结果不代表真实送达"
        );
    }

    private void enqueueTask(SubscriptionDeliveryRecord delivery) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(
                    Map.of("deliveryNo", delivery.getDeliveryNo())
            );
        } catch (RuntimeException exception) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    "订阅消息任务载荷生成失败"
            );
        }
        taskService.enqueue(new AsyncTaskService.TaskCommand(
                TASK_TYPE,
                delivery.getDeliveryNo()
                        + "-R" + delivery.getRetrySequence(),
                null,
                null,
                payload,
                50,
                delivery.getMaxAttempts(),
                null,
                "SUB:" + delivery.getDeliveryNo()
                        + ":" + delivery.getRetrySequence(),
                null
        ));
    }

    private SubscriptionDeliveryRecord requireDelivery(String deliveryNo) {
        SubscriptionDeliveryRecord delivery = mapper.selectByNo(deliveryNo);
        if (delivery == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return delivery;
    }

    private void requireRead(long userId) {
        permissionService.requireAccess(
                userId,
                READ_PERMISSION,
                null,
                null,
                null
        );
    }

    private String normalizeStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "投递状态不合法");
        }
        return normalized;
    }

    private DeliveryView toView(SubscriptionDeliveryRecord delivery) {
        return new DeliveryView(
                delivery.getDeliveryNo(),
                delivery.getUserId(),
                delivery.getMessageTitle(),
                delivery.getBusinessType(),
                delivery.getBusinessNo(),
                delivery.getChannel(),
                delivery.getTemplateCode(),
                delivery.getPagePath(),
                delivery.getStatus(),
                delivery.getAttemptCount(),
                delivery.getMaxAttempts(),
                delivery.getRetrySequence(),
                delivery.getLastErrorCode(),
                delivery.getLastError(),
                delivery.getSentAt(),
                delivery.getCreatedAt(),
                delivery.getUpdatedAt()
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

    private String limited(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.substring(0, Math.min(value.length(), maxLength));
    }

    public record DeliveryPage(
            long total,
            int page,
            int pageSize,
            List<DeliveryView> items
    ) {
    }

    public record DeliveryView(
            String deliveryNo,
            Long userId,
            String messageTitle,
            String businessType,
            String businessNo,
            String channel,
            String templateCode,
            String pagePath,
            String status,
            int attemptCount,
            int maxAttempts,
            int retrySequence,
            String lastErrorCode,
            String lastError,
            LocalDateTime sentAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record ChannelStatusView(
            String channel,
            String provider,
            boolean productionEnabled,
            String status,
            String message
    ) {
    }
}
