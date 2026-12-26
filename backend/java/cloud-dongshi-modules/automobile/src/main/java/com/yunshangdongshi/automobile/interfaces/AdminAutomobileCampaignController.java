package com.yunshangdongshi.automobile.interfaces;

import com.yunshangdongshi.automobile.application.AutomobileCampaignService;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.CampaignCommand;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.CampaignView;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.PageResult;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.RegistrationView;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/automobile/campaigns")
public class AdminAutomobileCampaignController {
    private final AutomobileCampaignService service;

    public AdminAutomobileCampaignController(AutomobileCampaignService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<CampaignView>> campaigns(
            Authentication authentication,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long modelId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listAdminCampaigns(
                        userId(authentication),
                        keyword,
                        status,
                        modelId,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{campaignNo}")
    public ApiResponse<CampaignView> campaign(
            Authentication authentication,
            @PathVariable String campaignNo
    ) {
        return ApiResponse.success(
                service.getAdminCampaign(
                        userId(authentication),
                        campaignNo
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping
    public ApiResponse<CampaignView> create(
            Authentication authentication,
            @Valid @RequestBody CampaignRequest request
    ) {
        return ApiResponse.success(
                service.createCampaign(
                        userId(authentication),
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/{campaignNo}")
    public ApiResponse<CampaignView> update(
            Authentication authentication,
            @PathVariable String campaignNo,
            @Valid @RequestBody CampaignRequest request
    ) {
        return ApiResponse.success(
                service.updateCampaign(
                        userId(authentication),
                        campaignNo,
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{campaignNo}/publish")
    public ApiResponse<CampaignView> publish(
            Authentication authentication,
            @PathVariable String campaignNo
    ) {
        return ApiResponse.success(
                service.publishCampaign(
                        userId(authentication),
                        campaignNo
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{campaignNo}/off-shelf")
    public ApiResponse<CampaignView> offShelf(
            Authentication authentication,
            @PathVariable String campaignNo
    ) {
        return ApiResponse.success(
                service.offShelfCampaign(
                        userId(authentication),
                        campaignNo
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{campaignNo}/registrations")
    public ApiResponse<PageResult<RegistrationView>> registrations(
            Authentication authentication,
            @PathVariable String campaignNo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listRegistrations(
                        userId(authentication),
                        campaignNo,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    private CampaignCommand command(CampaignRequest request) {
        return new CampaignCommand(
                request.title(),
                request.summary(),
                request.modelId(),
                request.ruleJson(),
                request.registrationEnabled()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    public record CampaignRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 500) String summary,
            @Positive Long modelId,
            @NotBlank @Size(max = 65536) String ruleJson,
            Boolean registrationEnabled
    ) {
    }
}
