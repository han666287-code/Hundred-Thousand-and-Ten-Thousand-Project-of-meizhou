package com.yunshangdongshi.village.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.village.application.VillageManagerAssignmentService;
import com.yunshangdongshi.village.domain.VillageManagerAssignmentRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminVillageManagerController {
    private final VillageManagerAssignmentService service;

    public AdminVillageManagerController(
            VillageManagerAssignmentService service
    ) {
        this.service = service;
    }

    @GetMapping("/villages/{villageId}/managers")
    public ApiResponse<List<VillageManagerAssignmentRecord>> list(
            Authentication auth,
            @PathVariable long villageId
    ) {
        return ApiResponse.success(
                service.list(
                        Long.parseLong(auth.getName()), villageId
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/villages/{villageId}/managers")
    public ApiResponse<VillageManagerAssignmentRecord> assign(
            Authentication auth,
            @PathVariable long villageId,
            @Valid @RequestBody ManagerAssignRequest request
    ) {
        return ApiResponse.success(
                service.assign(
                        Long.parseLong(auth.getName()),
                        villageId,
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/village-managers/{assignmentNo}/replace")
    public ApiResponse<VillageManagerAssignmentRecord> replace(
            Authentication auth,
            @PathVariable String assignmentNo,
            @Valid @RequestBody ManagerAssignRequest request
    ) {
        return ApiResponse.success(
                service.replace(
                        Long.parseLong(auth.getName()),
                        assignmentNo,
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/village-managers/{assignmentNo}/revoke")
    public ApiResponse<VillageManagerAssignmentService.RevokeResult> revoke(
            Authentication auth,
            @PathVariable String assignmentNo,
            @Valid @RequestBody RevokeRequest request
    ) {
        return ApiResponse.success(
                service.revoke(
                        Long.parseLong(auth.getName()),
                        assignmentNo,
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    private VillageManagerAssignmentService.AssignRequest command(
            ManagerAssignRequest request
    ) {
        return new VillageManagerAssignmentService.AssignRequest(
                request.userId(),
                request.effectiveFrom(),
                request.effectiveTo(),
                request.reason()
        );
    }

    public record ManagerAssignRequest(
            @Positive long userId,
            LocalDateTime effectiveFrom,
            LocalDateTime effectiveTo,
            @NotBlank @Size(max = 500) String reason
    ) {
    }

    public record RevokeRequest(
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
