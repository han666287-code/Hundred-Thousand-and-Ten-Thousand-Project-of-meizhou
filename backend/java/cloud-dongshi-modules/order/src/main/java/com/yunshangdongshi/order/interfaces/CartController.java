package com.yunshangdongshi.order.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.order.application.CartService;
import com.yunshangdongshi.order.domain.CartItemView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final CartService service;
    public CartController(CartService service) { this.service = service; }

    @GetMapping
    public ApiResponse<List<CartItemView>> list(Authentication auth, @RequestParam long villageId) {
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

    @PutMapping("/{itemId}")
    public ApiResponse<CartItemView> update(
            Authentication auth,
            @PathVariable long itemId,
            @RequestBody UpdateRequest request
    ) {
        return ApiResponse.success(
                service.updateItem(
                        Long.parseLong(auth.getName()), itemId,
                        request.quantity(), request.selected()
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/selection")
    public ApiResponse<Void> selectAll(
            Authentication auth,
            @RequestBody SelectAllRequest request
    ) {
        service.selectAll(
                Long.parseLong(auth.getName()), request.villageId(), request.selected()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/batch-delete")
    public ApiResponse<Void> batchDelete(
            Authentication auth,
            @RequestBody BatchDeleteRequest request
    ) {
        service.deleteMany(Long.parseLong(auth.getName()), request.itemIds());
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/merge")
    public ApiResponse<CartService.MergeResult> merge(
            Authentication auth,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody MergeRequest request
    ) {
        List<CartService.MergeItem> items = request.items() == null
                ? null
                : request.items().stream().map(item -> new CartService.MergeItem(
                        item.villageId(), item.productId(), item.quantity(), item.addedPrice()
                )).toList();
        return ApiResponse.success(
                service.merge(Long.parseLong(auth.getName()), idempotencyKey, items),
                RequestContext.currentRequestId()
        );
    }

    public record AddRequest(@NotNull Long villageId, @NotNull Long productId, @Positive int quantity) {}
    public record UpdateRequest(Integer quantity, Boolean selected) {}
    public record SelectAllRequest(@NotNull Long villageId, @NotNull Boolean selected) {}
    public record BatchDeleteRequest(List<Long> itemIds) {}
    public record MergeRequest(List<MergeItemRequest> items) {}
    public record MergeItemRequest(
            Long villageId,
            Long productId,
            Integer quantity,
            BigDecimal addedPrice
    ) {}
}
