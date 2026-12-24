package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<OrderRecord> create(
            Authentication auth,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateRequest request
    ) {
        return ApiResponse.success(service.create(
                Long.parseLong(auth.getName()), request.villageId(), idempotencyKey,
                request.receiverName(), request.receiverMobile(), request.receiverAddress(), request.remark()
        ), RequestContext.currentRequestId());
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderRecord> get(Authentication auth, @PathVariable String orderNo) {
        return ApiResponse.success(
                service.getForUser(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{orderNo}/items")
    public ApiResponse<java.util.List<OrderItemRecord>> items(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                service.listItemsForUser(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }
    @GetMapping
    public ApiResponse<java.util.List<OrderRecord>> list(
            Authentication authentication,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.success(
                service.listUser(Long.parseLong(authentication.getName()), limit),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{orderNo}/confirm-receipt")
    public ApiResponse<Void> confirmReceipt(Authentication auth, @PathVariable String orderNo) {
        service.confirmReceipt(Long.parseLong(auth.getName()), orderNo);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }
    @PostMapping("/{orderNo}/cancel")
    public ApiResponse<Void> cancel(Authentication auth, @PathVariable String orderNo) {
        service.cancelForUser(Long.parseLong(auth.getName()), orderNo, "用户取消");
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record CreateRequest(
            @NotNull Long villageId,
            @NotBlank String receiverName,
            @NotBlank String receiverMobile,
            @NotBlank String receiverAddress,
            String remark
    ) {
    }
}


