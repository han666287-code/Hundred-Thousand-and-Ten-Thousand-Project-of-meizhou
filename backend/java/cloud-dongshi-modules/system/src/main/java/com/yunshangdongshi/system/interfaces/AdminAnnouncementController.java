package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.AnnouncementService;
import com.yunshangdongshi.system.application.AnnouncementService.AdminAnnouncementView;
import com.yunshangdongshi.system.application.AnnouncementService.AnnouncementCommand;
import com.yunshangdongshi.system.application.AnnouncementService.PageResult;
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
@RequestMapping("/api/v1/admin/announcements")
public class AdminAnnouncementController {
    private final AnnouncementService service;

    public AdminAnnouncementController(AnnouncementService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<AdminAnnouncementView>> announcements(
            Authentication authentication,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String publisherType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listAdmin(
                        userId(authentication),
                        keyword,
                        status,
                        publisherType,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{announcementNo}")
    public ApiResponse<AdminAnnouncementView> announcement(
            Authentication authentication,
            @PathVariable String announcementNo
    ) {
        return ApiResponse.success(
                service.getAdmin(userId(authentication), announcementNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping
    public ApiResponse<AdminAnnouncementView> create(
            Authentication authentication,
            @Valid @RequestBody AnnouncementRequest request
    ) {
        return ApiResponse.success(
                service.create(userId(authentication), command(request)),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/{announcementNo}")
    public ApiResponse<AdminAnnouncementView> update(
            Authentication authentication,
            @PathVariable String announcementNo,
            @Valid @RequestBody AnnouncementRequest request
    ) {
        return ApiResponse.success(
                service.updateDraft(
                        userId(authentication),
                        announcementNo,
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{announcementNo}/publish")
    public ApiResponse<AdminAnnouncementView> publish(
            Authentication authentication,
            @PathVariable String announcementNo
    ) {
        return ApiResponse.success(
                service.publish(userId(authentication), announcementNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{announcementNo}/off-shelf")
    public ApiResponse<AdminAnnouncementView> offShelf(
            Authentication authentication,
            @PathVariable String announcementNo,
            @Valid @RequestBody OffShelfRequest request
    ) {
        return ApiResponse.success(
                service.offShelf(
                        userId(authentication),
                        announcementNo,
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    private AnnouncementCommand command(AnnouncementRequest request) {
        return new AnnouncementCommand(
                request.title(),
                request.summary(),
                request.content(),
                request.publisherType(),
                request.targetScope(),
                request.targetVillageId()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    public record AnnouncementRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 1000) String summary,
            @NotBlank @Size(max = 100000) String content,
            @NotBlank String publisherType,
            @NotBlank String targetScope,
            @Positive Long targetVillageId
    ) {
    }

    public record OffShelfRequest(
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
