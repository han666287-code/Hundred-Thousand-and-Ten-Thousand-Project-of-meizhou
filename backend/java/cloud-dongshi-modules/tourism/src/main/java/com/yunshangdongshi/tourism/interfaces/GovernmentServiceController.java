package com.yunshangdongshi.tourism.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.tourism.application.GovernmentServiceColumnService;
import com.yunshangdongshi.tourism.application.GovernmentServiceColumnService.PublicColumnView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/government")
public class GovernmentServiceController {
    private final GovernmentServiceColumnService service;

    public GovernmentServiceController(
            GovernmentServiceColumnService service
    ) {
        this.service = service;
    }

    @GetMapping("/columns")
    public ApiResponse<List<PublicColumnView>> columns() {
        return ApiResponse.success(
                service.listPublicColumns(),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/columns/{columnNo}")
    public ApiResponse<PublicColumnView> column(
            @PathVariable String columnNo
    ) {
        return ApiResponse.success(
                service.getPublicColumn(columnNo),
                RequestContext.currentRequestId()
        );
    }
}
