package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.OrderAddressService;
import com.yunshangdongshi.order.application.OrderCancellationService;
import com.yunshangdongshi.order.domain.OrderAddressChangeRecord;
import com.yunshangdongshi.order.domain.OrderCancellationRequestRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders/{orderNo}")
public class OrderAssistanceController {
    private final OrderCancellationService cancellationService;
    private final OrderAddressService addressService;

    public OrderAssistanceController(
            OrderCancellationService cancellationService,
            OrderAddressService addressService
    ) {
        this.cancellationService = cancellationService;
        this.addressService = addressService;
    }

    @PostMapping("/cancellation-requests")
    public ApiResponse<OrderCancellationRequestRecord> requestCancellation(
            Authentication auth,
            @PathVariable String orderNo,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CancellationRequest request
    ) {
        return ApiResponse.success(
                cancellationService.request(
                        Long.parseLong(auth.getName()),
                        orderNo,
                        idempotencyKey,
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/cancellation-requests")
    public ApiResponse<List<OrderCancellationRequestRecord>> listCancellationRequests(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                cancellationService.listForUser(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/address-changes")
    public ApiResponse<List<OrderAddressChangeRecord>> listAddressChanges(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                addressService.listForUser(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    public record CancellationRequest(
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
