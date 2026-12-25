package com.yunshangdongshi.inventory.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.inventory.domain.InventoryStock;
import com.yunshangdongshi.inventory.domain.InventoryWarningView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<InventoryStock>> list(
            Authentication authentication,
            @RequestParam(required = false) Long villageId
    ) {
        return ApiResponse.success(
                service.list(Long.parseLong(authentication.getName()), villageId),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/warnings")
    public ApiResponse<List<InventoryWarningView>> warnings(
            Authentication authentication,
            @RequestParam(required = false) Long villageId
    ) {
        return ApiResponse.success(
                service.listWarnings(Long.parseLong(authentication.getName()), villageId),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/adjust")
    public ApiResponse<Void> adjust(Authentication authentication, @Valid @RequestBody AdjustRequest request) {
        service.adjust(
                Long.parseLong(authentication.getName()),
                request.villageId(), request.productId(), request.quantity(),
                request.warningThreshold(), request.reason()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record AdjustRequest(
            @NotNull Long villageId,
            @NotNull Long productId,
            @NotNull Integer quantity,
            Integer warningThreshold,
            String reason
    ) {
    }
}
