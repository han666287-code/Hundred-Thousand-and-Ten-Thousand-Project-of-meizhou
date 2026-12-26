package com.yunshangdongshi.automobile.interfaces;

import com.yunshangdongshi.automobile.application.AutomobileInquiryService;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.ConsultationAdminView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.FollowUpView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.LeadDetailView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.LeadSummaryView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.PageResult;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.ReminderConfigView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.TestDriveAdminView;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin/automobile")
public class AdminAutomobileInquiryController {
    private final AutomobileInquiryService service;

    public AdminAutomobileInquiryController(AutomobileInquiryService service) {
        this.service = service;
    }

    @GetMapping("/leads")
    public ApiResponse<PageResult<LeadSummaryView>> leads(
            Authentication auth,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String assignmentStatus,
            @RequestParam(required = false) Long assignedUserId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listLeads(
                        userId(auth), keyword, assignmentStatus,
                        assignedUserId, page, pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/leads/{leadNo}")
    public ApiResponse<LeadDetailView> lead(
            Authentication auth,
            @PathVariable String leadNo
    ) {
        return ApiResponse.success(
                service.getLeadDetail(userId(auth), leadNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/leads/{leadNo}/assign")
    public ApiResponse<LeadSummaryView> assign(
            Authentication auth,
            @PathVariable String leadNo,
            @Valid @RequestBody AssignRequest request
    ) {
        return ApiResponse.success(
                service.assignLead(
                        userId(auth),
                        leadNo,
                        request.assignedUserId(),
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/leads/{leadNo}/follow-ups")
    public ApiResponse<FollowUpView> followUp(
            Authentication auth,
            @PathVariable String leadNo,
            @Valid @RequestBody FollowUpRequest request
    ) {
        return ApiResponse.success(
                service.addFollowUp(
                        userId(auth),
                        leadNo,
                        request.content(),
                        request.nextFollowUpAt()
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/consultations")
    public ApiResponse<PageResult<ConsultationAdminView>> consultations(
            Authentication auth,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long modelId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listConsultations(
                        userId(auth), keyword, modelId, page, pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/test-drives")
    public ApiResponse<PageResult<TestDriveAdminView>> testDrives(
            Authentication auth,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long modelId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listTestDrives(
                        userId(auth), keyword, modelId, page, pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/reminder-config")
    public ApiResponse<ReminderConfigView> reminderConfig(Authentication auth) {
        return ApiResponse.success(
                service.getReminderConfig(userId(auth)),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/reminder-config")
    public ApiResponse<ReminderConfigView> updateReminderConfig(
            Authentication auth,
            @Valid @RequestBody ReminderConfigRequest request
    ) {
        return ApiResponse.success(
                service.updateReminderConfig(
                        userId(auth),
                        new AutomobileInquiryService.ReminderConfigCommand(
                                request.enabled(), request.unfollowedHours()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    public record AssignRequest(
            @NotNull @Positive Long assignedUserId,
            @NotBlank @Size(max = 500) String reason
    ) {
    }

    public record FollowUpRequest(
            @NotBlank @Size(max = 1000) String content,
            Instant nextFollowUpAt
    ) {
    }

    public record ReminderConfigRequest(
            @NotNull Boolean enabled,
            Integer unfollowedHours
    ) {
    }
}
