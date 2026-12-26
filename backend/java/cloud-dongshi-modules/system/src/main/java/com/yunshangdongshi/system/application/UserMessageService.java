package com.yunshangdongshi.system.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.system.domain.SubscriptionDeliveryRecord;
import com.yunshangdongshi.system.domain.UserMessageRecord;
import com.yunshangdongshi.system.persistence.UserMessageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class UserMessageService {
    private final UserMessageMapper mapper;
    private final IdentityProfileService identityProfileService;
    private final SubscriptionMessageDeliveryService deliveryService;

    public UserMessageService(
            UserMessageMapper mapper,
            IdentityProfileService identityProfileService,
            SubscriptionMessageDeliveryService deliveryService
    ) {
        this.mapper = mapper;
        this.identityProfileService = identityProfileService;
        this.deliveryService = deliveryService;
    }

    @Transactional
    public MessageCreatedView createBusinessMessage(
            BusinessMessageCommand command
    ) {
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "业务消息不能为空");
        }
        if (command.userId() == null || command.userId() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "接收用户编号不合法");
        }
        IdentityUser user = identityProfileService.currentUser(command.userId());
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "接收用户账号不可用");
        }
        String businessType = requiredText(
                command.businessType(),
                "业务类型",
                64
        );
        String businessNo = requiredText(
                command.businessNo(),
                "业务编号",
                128
        );
        String title = requiredText(command.title(), "消息标题", 200);
        String content = requiredText(command.content(), "消息内容", 10000);
        String linkPath = optionalLink(command.linkPath());
        LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC);

        UserMessageRecord message = new UserMessageRecord();
        message.setMessageNo("MSG-" + UUID.randomUUID());
        message.setUserId(command.userId());
        message.setMessageType("BUSINESS");
        message.setBusinessType(businessType);
        message.setBusinessNo(businessNo);
        message.setTitle(title);
        message.setContent(content);
        message.setLinkPath(linkPath);
        message.setStatus("UNREAD");
        message.setCreatedAt(createdAt);
        boolean created = mapper.insertIgnore(message) == 1;
        if (!created) {
            message = mapper.selectByFact(
                    message.getUserId(),
                    businessType,
                    businessNo
            );
        }

        SubscriptionDeliverySummary deliverySummary = null;
        if (created && Boolean.TRUE.equals(command.subscriptionRequested())) {
            SubscriptionDeliveryRecord delivery =
                    deliveryService.createForMessage(
                            message,
                            optionalText(command.subscriptionTemplateCode(), 128),
                            optionalText(command.subscriptionPagePath(), 500)
                    );
            deliverySummary = new SubscriptionDeliverySummary(
                    delivery.getDeliveryNo(),
                    delivery.getStatus(),
                    delivery.getLastErrorCode()
            );
        }
        return new MessageCreatedView(
                message.getMessageNo(),
                message.getUserId(),
                message.getStatus(),
                message.getCreatedAt(),
                created,
                deliverySummary
        );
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

    private String optionalLink(String value) {
        String normalized = optionalText(value, 500);
        if (normalized == null) {
            return null;
        }
        if (!normalized.startsWith("/pages/")) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "消息跳转路径必须为小程序 /pages/ 内部路径"
            );
        }
        return normalized;
    }

    public record BusinessMessageCommand(
            Long userId,
            String businessType,
            String businessNo,
            String title,
            String content,
            String linkPath,
            Boolean subscriptionRequested,
            String subscriptionTemplateCode,
            String subscriptionPagePath
    ) {
    }

    public record SubscriptionDeliverySummary(
            String deliveryNo,
            String status,
            String lastErrorCode
    ) {
    }

    public record MessageCreatedView(
            String messageNo,
            Long userId,
            String status,
            LocalDateTime createdAt,
            boolean created,
            SubscriptionDeliverySummary subscriptionDelivery
    ) {
    }
}
