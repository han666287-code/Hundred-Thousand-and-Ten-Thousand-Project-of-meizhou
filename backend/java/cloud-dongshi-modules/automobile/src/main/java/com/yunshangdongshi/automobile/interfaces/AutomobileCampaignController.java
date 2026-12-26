package com.yunshangdongshi.automobile.interfaces;

import com.yunshangdongshi.automobile.application.AutomobileCampaignService;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.CampaignView;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.PageResult;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.RegistrationCommand;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.RegistrationCreatedView;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/automobile/campaigns")
public class AutomobileCampaignController {
    private final AutomobileCampaignService service;

    public AutomobileCampaignController(AutomobileCampaignService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<CampaignView>> campaigns(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long modelId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listPublicCampaigns(
                        keyword,
                        modelId,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{campaignNo}")
    public ApiResponse<CampaignView> campaign(
            @PathVariable String campaignNo
    ) {
        return ApiResponse.success(
                service.getPublicCampaign(campaignNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{campaignNo}/registrations")
    public ApiResponse<RegistrationCreatedView> register(
            Authentication authentication,
            @PathVariable String campaignNo,
            @Valid @RequestBody RegistrationRequest request
    ) {
        return ApiResponse.success(
                service.register(
                        Long.parseLong(authentication.getName()),
                        campaignNo,
                        new RegistrationCommand(
                                request.contactName(),
                                request.contactMobile(),
                                request.registrationData()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    public record RegistrationRequest(
            @NotBlank @Size(max = 100) String contactName,
            @NotBlank
            @Pattern(regexp = "^1[3-9]\\d{9}$")
            String contactMobile,
            Map<String, Object> registrationData
    ) {
    }
}
