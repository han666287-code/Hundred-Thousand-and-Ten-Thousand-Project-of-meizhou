package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.MessageCenterService;
import com.yunshangdongshi.system.application.MessageCenterService.InboxPage;
import com.yunshangdongshi.system.application.MessageCenterService.ReadResult;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/messages")
public class MessageCenterController {
    private final MessageCenterService service;

    public MessageCenterController(MessageCenterService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<InboxPage> inbox(
            Authentication authentication,
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.inbox(
                        userId(authentication),
                        scene,
                        villageId,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountView> unreadCount(
            Authentication authentication,
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) Long villageId
    ) {
        return ApiResponse.success(
                new UnreadCountView(service.unreadCount(
                        userId(authentication),
                        scene,
                        villageId
                )),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{itemType}/{itemNo}/read")
    public ApiResponse<ReadResult> read(
            Authentication authentication,
            @PathVariable String itemType,
            @PathVariable String itemNo,
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) Long villageId
    ) {
        return ApiResponse.success(
                service.markRead(
                        userId(authentication),
                        itemType,
                        itemNo,
                        scene,
                        villageId
                ),
                RequestContext.currentRequestId()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    public record UnreadCountView(long unreadCount) {
    }
}
