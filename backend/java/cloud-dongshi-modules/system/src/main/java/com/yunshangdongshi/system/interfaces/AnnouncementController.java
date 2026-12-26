package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.AnnouncementService;
import com.yunshangdongshi.system.application.AnnouncementService.PageResult;
import com.yunshangdongshi.system.application.AnnouncementService.PublicAnnouncementView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/announcements")
public class AnnouncementController {
    private final AnnouncementService service;

    public AnnouncementController(AnnouncementService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<PublicAnnouncementView>> announcements(
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listPublic(scene, villageId, page, pageSize),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{announcementNo}")
    public ApiResponse<PublicAnnouncementView> announcement(
            @PathVariable String announcementNo,
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) Long villageId
    ) {
        return ApiResponse.success(
                service.getPublic(announcementNo, scene, villageId),
                RequestContext.currentRequestId()
        );
    }
}
