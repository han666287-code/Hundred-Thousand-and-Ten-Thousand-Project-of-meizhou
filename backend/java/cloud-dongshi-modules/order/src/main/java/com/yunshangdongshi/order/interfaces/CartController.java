package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.CartService;
import com.yunshangdongshi.order.domain.CartItemRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final CartService service;
    public CartController(CartService service) { this.service = service; }

    @GetMapping
    public ApiResponse<List<CartItemRecord>> list(Authentication auth, @RequestParam long villageId) {
        return ApiResponse.success(service.list(Long.parseLong(auth.getName()), villageId),
                RequestContext.currentRequestId());
    }

    @PostMapping
    public ApiResponse<Void> add(Authentication auth, @Valid @RequestBody AddRequest request) {
        service.add(Long.parseLong(auth.getName()), request.villageId(), request.productId(), request.quantity());
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @DeleteMapping("/{itemId}")
    public ApiResponse<Void> delete(Authentication auth, @PathVariable long itemId) {
        service.delete(Long.parseLong(auth.getName()), itemId);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record AddRequest(@NotNull Long villageId, @NotNull Long productId, @Positive int quantity) {}
}
