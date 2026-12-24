package com.yunshangdongshi.village.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.village.application.VillageService;
import com.yunshangdongshi.village.domain.VillageRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/villages")
public class VillageController {
    private final VillageService service;

    public VillageController(VillageService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<VillageRecord>> list(
            Authentication authentication,
            @RequestParam(required = false) Long organizationId
    ) {
        return ApiResponse.success(
                service.list(Long.parseLong(authentication.getName()), organizationId),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping
    public ApiResponse<VillageRecord> create(
            Authentication authentication,
            @Valid @RequestBody CreateVillageRequest request
    ) {
        VillageRecord village = new VillageRecord();
        village.setVillageCode(request.villageCode());
        village.setVillageName(request.villageName());
        village.setOrganizationId(request.organizationId());
        village.setProvince(request.province());
        village.setCity(request.city());
        village.setDistrict(request.district());
        village.setTown(request.town());
        return ApiResponse.success(
                service.create(Long.parseLong(authentication.getName()), village),
                RequestContext.currentRequestId()
        );
    }

    @PatchMapping("/{villageId}/status")
    public ApiResponse<Void> changeStatus(
            Authentication authentication,
            @PathVariable long villageId,
            @Valid @RequestBody StatusRequest request
    ) {
        service.changeStatus(Long.parseLong(authentication.getName()), villageId, request.status());
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{villageId}/licenses")
    public ApiResponse<Void> submitLicense(
            Authentication authentication,
            @PathVariable long villageId,
            @RequestBody LicenseRequest request
    ) {
        service.submitLicense(Long.parseLong(authentication.getName()), villageId, request.fileId());
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{villageId}/licenses/review")
    public ApiResponse<Void> reviewLicense(
            Authentication authentication,
            @PathVariable long villageId,
            @RequestBody LicenseReviewRequest request
    ) {
        service.reviewLicense(
                Long.parseLong(authentication.getName()), villageId, request.approved(), request.reason()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record CreateVillageRequest(
            @NotBlank String villageCode,
            @NotBlank String villageName,
            @NotNull Long organizationId,
            String province,
            String city,
            String district,
            String town
    ) {
    }

    public record StatusRequest(@NotBlank String status) {
    }

    public record LicenseRequest(Long fileId) {
    }

    public record LicenseReviewRequest(boolean approved, String reason) {
    }
}
