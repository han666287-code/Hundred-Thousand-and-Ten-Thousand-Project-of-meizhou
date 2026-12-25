package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.OrderAddressService;
import com.yunshangdongshi.order.application.OrderContact;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderAddressChangeRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.domain.OrderStatusHistoryRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
    private final OrderService orderService;
    private final OrderAddressService addressService;

    public AdminOrderController(
            OrderService orderService,
            OrderAddressService addressService
    ) {
        this.orderService = orderService;
        this.addressService = addressService;
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderRecord> get(Authentication auth, @PathVariable String orderNo) {
        return ApiResponse.success(
                orderService.getForAdmin(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{orderNo}/history")
    public ApiResponse<List<OrderStatusHistoryRecord>> history(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                orderService.listHistoryForAdmin(
                        Long.parseLong(auth.getName()), orderNo
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{orderNo}/address-changes")
    public ApiResponse<List<OrderAddressChangeRecord>> listAddressChanges(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                addressService.listForAdmin(
                        Long.parseLong(auth.getName()), orderNo
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{orderNo}/address-changes")
    public ApiResponse<OrderAddressChangeRecord> changeAddress(
            Authentication auth,
            @PathVariable String orderNo,
            @Valid @RequestBody AddressChangeRequest request
    ) {
        OrderContact contact = new OrderContact(
                request.receiverName(),
                request.receiverMobile(),
                request.receiverProvince(),
                request.receiverCity(),
                request.receiverDistrict(),
                request.receiverDetailAddress()
        );
        return ApiResponse.success(
                addressService.changeAddress(
                        Long.parseLong(auth.getName()),
                        orderNo,
                        request.addressId(),
                        contact,
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record AddressChangeRequest(
            Long addressId,
            @Size(max = 100) String receiverName,
            @Size(max = 11) String receiverMobile,
            @Size(max = 50) String receiverProvince,
            @Size(max = 50) String receiverCity,
            @Size(max = 50) String receiverDistrict,
            @Size(max = 500) String receiverDetailAddress,
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
