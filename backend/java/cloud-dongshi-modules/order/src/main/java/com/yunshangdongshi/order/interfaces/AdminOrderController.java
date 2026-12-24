package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
    private final OrderService service;

    public AdminOrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderRecord> get(Authentication auth, @PathVariable String orderNo) {
        return ApiResponse.success(
                service.getForAdmin(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }
}
