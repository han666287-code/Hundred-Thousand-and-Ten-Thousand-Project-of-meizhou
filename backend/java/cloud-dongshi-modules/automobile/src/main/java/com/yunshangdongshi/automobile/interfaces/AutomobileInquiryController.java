package com.yunshangdongshi.automobile.interfaces;

import com.yunshangdongshi.automobile.application.AutomobileInquiryService;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.ConsultationCreatedView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.TestDriveCreatedView;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/automobile")
public class AutomobileInquiryController {
    private final AutomobileInquiryService service;

    public AutomobileInquiryController(AutomobileInquiryService service) {
        this.service = service;
    }

    @PostMapping("/consultations")
    public ApiResponse<ConsultationCreatedView> createConsultation(
            Authentication authentication,
            @Valid @RequestBody ConsultationRequest request
    ) {
        return ApiResponse.success(
                service.createConsultation(
                        Long.parseLong(authentication.getName()),
                        new AutomobileInquiryService.ConsultationCommand(
                                request.modelId(),
                                request.contactName(),
                                request.contactMobile(),
                                request.content()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/test-drives")
    public ApiResponse<TestDriveCreatedView> createTestDrive(
            Authentication authentication,
            @Valid @RequestBody TestDriveRequest request
    ) {
        return ApiResponse.success(
                service.createTestDrive(
                        Long.parseLong(authentication.getName()),
                        new AutomobileInquiryService.TestDriveCommand(
                                request.modelId(),
                                request.contactName(),
                                request.contactMobile(),
                                request.preferredTimeSlot(),
                                request.note()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    public record ConsultationRequest(
            Long modelId,
            @NotBlank @Size(max = 100) String contactName,
            @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$") String contactMobile,
            @NotBlank @Size(max = 2000) String content
    ) {
    }

    public record TestDriveRequest(
            @NotNull Long modelId,
            @NotBlank @Size(max = 100) String contactName,
            @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$") String contactMobile,
            @NotBlank @Size(max = 200) String preferredTimeSlot,
            @Size(max = 500) String note
    ) {
    }
}
