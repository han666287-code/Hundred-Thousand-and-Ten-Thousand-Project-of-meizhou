package com.yunshangdongshi.identity.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.identity.application.TeacherImportService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/admin/teacher-imports")
public class TeacherImportController {
    private final TeacherImportService service;

    public TeacherImportController(TeacherImportService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    public ApiResponse<TeacherImportService.PreviewResult> preview(
            Authentication authentication,
            @RequestParam long organizationId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestParam MultipartFile file
    ) throws IOException {
        return ApiResponse.success(
                service.preview(
                        Long.parseLong(authentication.getName()),
                        organizationId,
                        idempotencyKey,
                        file.getInputStream()
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{batchNo}/confirm")
    public ApiResponse<Void> confirm(
            Authentication authentication,
            @PathVariable String batchNo
    ) {
        service.confirm(Long.parseLong(authentication.getName()), batchNo);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }
}
