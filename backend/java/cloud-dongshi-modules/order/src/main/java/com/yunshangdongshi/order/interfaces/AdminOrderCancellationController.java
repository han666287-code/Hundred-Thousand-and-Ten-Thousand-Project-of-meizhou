package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.OrderCancellationService;
import com.yunshangdongshi.order.domain.OrderCancellationRequestRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/order-cancellation-requests")
public class AdminOrderCancellationController {
    private final OrderCancellationService service;

    public AdminOrderCancellationController(OrderCancellationService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<OrderCancellationRequestRecord>> list(
            Authentication auth,
            @RequestParam(required = false) Long villageId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                service.listForAdmin(
                        Long.parseLong(auth.getName()), villageId, status, limit
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{requestNo}/decision")
    public ApiResponse<OrderCancellationRequestRecord> decide(
            Authentication auth,
            @PathVariable String requestNo,
            @Valid @RequestBody DecisionRequest request
    ) {
        return ApiResponse.success(
                service.decide(
                        Long.parseLong(auth.getName()),
                        requestNo,
                        request.decision(),
                        request.note()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record DecisionRequest(
            @NotNull OrderCancellationService.Decision decision,
            @NotBlank @Size(max = 500) String note
    ) {
    }
}
