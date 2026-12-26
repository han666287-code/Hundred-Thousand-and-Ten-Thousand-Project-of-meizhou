package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.OrderContact;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.FreightQuoteView;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.domain.OrderStatusHistoryRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
                request.addressId(), contact(request), request.remark(),
                request.shareCode()
        ), RequestContext.currentRequestId());
    }

    @PostMapping("/freight-quote")
    public ApiResponse<FreightQuoteView> quoteFreight(
            Authentication auth,
            @Valid @RequestBody FreightQuoteRequest request
    ) {
        return ApiResponse.success(
                service.quoteFreight(
                        Long.parseLong(auth.getName()),
                        request.villageId(),
                        request.addressId(),
                        contact(request)
                ),
                RequestContext.currentRequestId()
        );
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

    @GetMapping("/{orderNo}/history")
    public ApiResponse<java.util.List<OrderStatusHistoryRecord>> history(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                service.listHistoryForUser(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{orderNo}/cancel")
    public ApiResponse<Void> cancel(
            Authentication auth,
            @PathVariable String orderNo,
            @Valid @RequestBody(required = false) CancelRequest request
    ) {
        String reason = request == null || request.reason() == null || request.reason().isBlank()
                ? "用户取消" : request.reason().trim();
        service.cancelForUser(Long.parseLong(auth.getName()), orderNo, reason);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record CreateRequest(
            @NotNull Long villageId,
            Long addressId,
            @Size(max = 100) String receiverName,
            @Size(max = 11) String receiverMobile,
            @Size(max = 50) String receiverProvince,
            @Size(max = 50) String receiverCity,
            @Size(max = 50) String receiverDistrict,
            @Size(max = 500) String receiverDetailAddress,
            @Size(max = 100) String remark,
            @Size(max = 64) String shareCode
    ) {
    }

    public record FreightQuoteRequest(
            @NotNull Long villageId,
            Long addressId,
            @Size(max = 100) String receiverName,
            @Size(max = 11) String receiverMobile,
            @Size(max = 50) String receiverProvince,
            @Size(max = 50) String receiverCity,
            @Size(max = 50) String receiverDistrict,
            @Size(max = 500) String receiverDetailAddress
    ) {
    }

    public record CancelRequest(@Size(max = 500) String reason) {
    }

    private static OrderContact contact(CreateRequest request) {
        return new OrderContact(
                request.receiverName(),
                request.receiverMobile(),
                request.receiverProvince(),
                request.receiverCity(),
                request.receiverDistrict(),
                request.receiverDetailAddress()
        );
    }

    private static OrderContact contact(FreightQuoteRequest request) {
        return new OrderContact(
                request.receiverName(),
                request.receiverMobile(),
                request.receiverProvince(),
                request.receiverCity(),
                request.receiverDistrict(),
                request.receiverDetailAddress()
        );
    }
}


