package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.SubscriptionMessageDeliveryService;
import com.yunshangdongshi.system.application.SubscriptionMessageDeliveryService.ChannelStatusView;
import com.yunshangdongshi.system.application.SubscriptionMessageDeliveryService.DeliveryPage;
import com.yunshangdongshi.system.application.SubscriptionMessageDeliveryService.DeliveryView;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/messages")
public class AdminMessageController {
    private final SubscriptionMessageDeliveryService service;

    public AdminMessageController(SubscriptionMessageDeliveryService service) {
        this.service = service;
    }

    @GetMapping("/deliveries")
    public ApiResponse<DeliveryPage> deliveries(
            Authentication authentication,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listDeliveries(
                        userId(authentication),
                        status,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/deliveries/{deliveryNo}/retry")
    public ApiResponse<DeliveryView> retry(
            Authentication authentication,
            @PathVariable String deliveryNo
    ) {
        var pending = service.retryManually(
                userId(authentication),
                deliveryNo
        );
        return ApiResponse.success(
                new DeliveryView(
                        pending.getDeliveryNo(),
                        pending.getUserId(),
                        pending.getMessageTitle(),
                        pending.getBusinessType(),
                        pending.getBusinessNo(),
                        pending.getChannel(),
                        pending.getTemplateCode(),
                        pending.getPagePath(),
                        pending.getStatus(),
                        pending.getAttemptCount(),
                        pending.getMaxAttempts(),
                        pending.getRetrySequence(),
                        pending.getLastErrorCode(),
                        pending.getLastError(),
                        pending.getSentAt(),
                        pending.getCreatedAt(),
                        pending.getUpdatedAt()
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/channel-status")
    public ApiResponse<ChannelStatusView> channelStatus(
            Authentication authentication
    ) {
        return ApiResponse.success(
                service.channelStatus(userId(authentication)),
                RequestContext.currentRequestId()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }
}
