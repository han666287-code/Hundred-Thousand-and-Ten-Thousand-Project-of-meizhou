package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.FileService;
import com.yunshangdongshi.system.domain.FileMetadataRecord;
import com.yunshangdongshi.system.domain.FileUploadView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {
    private final FileService service;

    public FileController(FileService service) {
        this.service = service;
    }

    @PostMapping("/upload-sessions")
    public ApiResponse<FileUploadView> createUpload(
            Authentication authentication,
            @Valid @RequestBody UploadRequest request
    ) {
        return ApiResponse.success(
                service.createUploadSession(
                        Long.parseLong(authentication.getName()),
                        request.originalName(), request.mimeType(), request.sizeBytes(),
                        request.organizationId(), request.villageId(),
                        request.businessType(), request.businessId()
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{uploadNo}/confirm")
    public ApiResponse<FileMetadataRecord> confirm(
            Authentication authentication,
            @PathVariable String uploadNo
    ) {
        return ApiResponse.success(
                service.confirmUpload(Long.parseLong(authentication.getName()), uploadNo),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{fileNo}/url")
    public ApiResponse<URI> download(Authentication authentication, @PathVariable String fileNo) {
        return ApiResponse.success(
                service.getDownloadUrl(Long.parseLong(authentication.getName()), fileNo),
                RequestContext.currentRequestId()
        );
    }

    public record UploadRequest(
            @NotBlank String originalName,
            @NotBlank String mimeType,
            @NotNull Long sizeBytes,
            Long organizationId,
            Long villageId,
            @NotBlank String businessType,
            String businessId
    ) {
    }
}
