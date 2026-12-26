package com.yunshangdongshi.system.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.FileMetadataRecord;
import com.yunshangdongshi.system.domain.FileSessionRecord;
import com.yunshangdongshi.system.domain.FileUploadView;
import com.yunshangdongshi.system.persistence.FileMapper;
import com.yunshangdongshi.infrastructure.storage.ObjectStoragePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.HexFormat;

@Service
public class FileService {
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final List<String> ALLOWED_MIME_TYPES = List.of(
            "image/jpeg", "image/png", "image/webp",
            "video/mp4",
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-excel",
            "text/plain"
    );

    private final FileMapper mapper;
    private final ObjectStoragePort storage;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public FileService(
            FileMapper mapper,
            ObjectStoragePort storage,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.storage = storage;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    @Transactional
    public FileUploadView createUploadSession(
            long userId,
            String originalName,
            String expectedMime,
            Long expectedSize,
            Long organizationId,
            Long villageId,
            String businessType,
            String businessId
    ) {
        validateExpectedFile(originalName, expectedMime, expectedSize);
        String uploadNo = "UPL-" + UUID.randomUUID();
        String objectKey = "p2/" + userId + "/" + uploadNo + extension(originalName);
        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        FileSessionRecord session = new FileSessionRecord();
        session.setUploadNo(uploadNo);
        session.setObjectKey(objectKey);
        session.setOriginalName(originalName);
        session.setExpectedMime(expectedMime);
        session.setExpectedSize(expectedSize);
        session.setOwnerUserId(userId);
        session.setOrganizationId(organizationId);
        session.setVillageId(villageId);
        session.setBusinessType(businessType);
        session.setBusinessId(businessId);
        session.setExpiresAt(expiresAt);
        mapper.insertSession(session);
        URI url = storage.createUploadUrl(objectKey, expectedMime, Duration.ofMinutes(15));
        return new FileUploadView(uploadNo, url, expiresAt);
    }

    @Transactional
    public FileMetadataRecord confirmUpload(long userId, String uploadNo) {
        FileSessionRecord session = mapper.selectSession(uploadNo);
        if (session == null || session.getOwnerUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"PENDING".equals(session.getStatus())
                || session.getExpiresAt().isBefore(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new BusinessException(ErrorCode.CONFLICT, "上传会话已失效");
        }
        ObjectStoragePort.StoredObject object = storage.read(session.getObjectKey());
        if (object.content().length > MAX_FILE_SIZE) {
            mapper.updateSessionStatus(uploadNo, "REJECTED");
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件超过大小限制");
        }
        String scanStatus = "CLEAN";
        String scanMessage = null;
        String fileStatus = "ACTIVE";
        if (isExecutableOrEicar(object.content())) {
            scanStatus = "INFECTED";
            scanMessage = "文件内容未通过安全扫描";
            fileStatus = "QUARANTINED";
        }

        FileMetadataRecord metadata = new FileMetadataRecord();
        metadata.setFileNo("FIL-" + UUID.randomUUID());
        metadata.setObjectKey(session.getObjectKey());
        metadata.setOriginalName(session.getOriginalName());
        metadata.setMimeType(object.contentType() == null
                ? session.getExpectedMime()
                : object.contentType());
        metadata.setSizeBytes(object.content().length);
        metadata.setSha256(sha256(object.content()));
        metadata.setOwnerUserId(userId);
        metadata.setOrganizationId(session.getOrganizationId());
        metadata.setVillageId(session.getVillageId());
        metadata.setBusinessType(session.getBusinessType());
        metadata.setBusinessId(session.getBusinessId());
        metadata.setSensitivity("INTERNAL");
        metadata.setScanStatus(scanStatus);
        metadata.setScanMessage(scanMessage);
        metadata.setStatus(fileStatus);
        mapper.insertMetadata(metadata);
        mapper.updateSessionStatus(uploadNo, "COMPLETED");
        auditService.record(
                userId, session.getOrganizationId(), session.getVillageId(), "SYSTEM",
                "CONFIRM_FILE", "FILE", metadata.getFileNo(), scanStatus, session.getBusinessType()
        );
        return metadata;
    }

    public FileMetadataRecord requireOwnedActiveFile(long userId, String fileNo) {
        FileMetadataRecord metadata = mapper.selectMetadata(fileNo);
        if (metadata == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (metadata.getOwnerUserId() == null || metadata.getOwnerUserId() != userId) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (!"ACTIVE".equals(metadata.getStatus()) || !"CLEAN".equals(metadata.getScanStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "文件处于隔离状态");
        }
        return metadata;
    }

    public FileMetadataRecord requireOwnedImage(long userId, String fileNo) {
        FileMetadataRecord metadata = requireOwnedActiveFile(userId, fileNo);
        if (metadata.getMimeType() == null || !metadata.getMimeType().startsWith("image/")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件必须为图片");
        }
        return metadata;
    }

    public FileMetadataRecord requireOwnedEvidenceFile(long userId, String fileNo) {
        FileMetadataRecord metadata = requireOwnedActiveFile(userId, fileNo);
        String mimeType = metadata.getMimeType();
        if (mimeType == null
                || !(mimeType.startsWith("image/") || mimeType.startsWith("video/"))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "售后凭证必须为图片或视频");
        }
        return metadata;
    }

    public FileMetadataRecord bindEvidenceScope(
            long uploaderUserId,
            String fileNo,
            Long organizationId,
            Long villageId
    ) {
        if (villageId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "凭证所属村庄不能为空");
        }
        FileMetadataRecord metadata = requireOwnedEvidenceFile(uploaderUserId, fileNo);
        mapper.updateScope(fileNo, organizationId, villageId);
        metadata.setOrganizationId(organizationId);
        metadata.setVillageId(villageId);
        return metadata;
    }

    public URI getDownloadUrl(long userId, String fileNo) {
        FileMetadataRecord metadata = mapper.selectMetadata(fileNo);
        if (metadata == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"ACTIVE".equals(metadata.getStatus()) || !"CLEAN".equals(metadata.getScanStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "文件处于隔离状态");
        }
        boolean owner = metadata.getOwnerUserId() == userId;
        boolean administrator = permissionService.canAccess(
                userId, "file:read",
                metadata.getOrganizationId(), metadata.getVillageId(), metadata.getOwnerUserId()
        );
        if (!owner && !administrator) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return storage.createDownloadUrl(metadata.getObjectKey(), Duration.ofMinutes(5));
    }

    public URI getPublicImageUrl(String fileNo) {
        FileMetadataRecord metadata = mapper.selectMetadata(fileNo);
        if (metadata == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"ACTIVE".equals(metadata.getStatus())
                || !"CLEAN".equals(metadata.getScanStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "文件处于隔离状态");
        }
        String mimeType = metadata.getMimeType();
        if (mimeType == null || !mimeType.startsWith("image/")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "公开文件必须为图片");
        }
        return storage.createDownloadUrl(metadata.getObjectKey(), Duration.ofMinutes(5));
    }

    private void validateExpectedFile(String originalName, String mime, Long size) {
        if (originalName == null || originalName.isBlank() || originalName.contains("..")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件名不合法");
        }
        if (mime == null || !ALLOWED_MIME_TYPES.contains(mime)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件类型不合法");
        }
        if (size == null || size <= 0 || size > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件大小不合法");
        }
    }

    private boolean isExecutableOrEicar(byte[] content) {
        if (content.length >= 2 && ((content[0] == 'M' && content[1] == 'Z')
                || (content[0] == 0x7f && content[1] == 'E'))) {
            return true;
        }
        String text = new String(content, StandardCharsets.US_ASCII);
        return text.contains("EICAR-STANDARD-ANTIVIRUS-TEST-FILE");
    }

    private String extension(String originalName) {
        int index = originalName.lastIndexOf('.');
        return index < 0 ? "" : originalName.substring(index).toLowerCase();
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}


