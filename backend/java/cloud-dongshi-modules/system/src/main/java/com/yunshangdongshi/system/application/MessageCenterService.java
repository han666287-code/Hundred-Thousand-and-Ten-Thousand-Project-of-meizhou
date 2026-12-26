package com.yunshangdongshi.system.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.system.domain.AnnouncementRecord;
import com.yunshangdongshi.system.domain.InboxItemRecord;
import com.yunshangdongshi.system.persistence.AnnouncementMapper;
import com.yunshangdongshi.system.persistence.MessageInboxMapper;
import com.yunshangdongshi.system.persistence.UserMessageMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class MessageCenterService {
    private static final Set<String> SCENES = Set.of(
            "GENERAL", "AUTOMOBILE"
    );
    private static final Set<String> ITEM_TYPES = Set.of(
            "BUSINESS", "ANNOUNCEMENT"
    );

    private final MessageInboxMapper inboxMapper;
    private final UserMessageMapper messageMapper;
    private final AnnouncementMapper announcementMapper;
    private final IdentityProfileService identityProfileService;

    public MessageCenterService(
            MessageInboxMapper inboxMapper,
            UserMessageMapper messageMapper,
            AnnouncementMapper announcementMapper,
            IdentityProfileService identityProfileService
    ) {
        this.inboxMapper = inboxMapper;
        this.messageMapper = messageMapper;
        this.announcementMapper = announcementMapper;
        this.identityProfileService = identityProfileService;
    }

    public InboxPage inbox(
            long userId,
            String scene,
            Long villageId,
            int page,
            int pageSize
    ) {
        requireActiveUser(userId);
        String normalizedScene = normalizeScene(scene);
        Long normalizedVillageId = positiveIdOrNull(
                villageId,
                "村庄编号不合法"
        );
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = inboxMapper.countInbox(
                userId,
                normalizedScene,
                normalizedVillageId
        );
        List<InboxItemView> items = inboxMapper.selectInbox(
                userId,
                normalizedScene,
                normalizedVillageId,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toItemView).toList();
        return new InboxPage(total, safePage, safeSize, items);
    }

    public long unreadCount(
            long userId,
            String scene,
            Long villageId
    ) {
        requireActiveUser(userId);
        return inboxMapper.countUnread(
                userId,
                normalizeScene(scene),
                positiveIdOrNull(villageId, "村庄编号不合法")
        );
    }

    public ReadResult markRead(
            long userId,
            String itemType,
            String itemNo,
            String scene,
            Long villageId
    ) {
        requireActiveUser(userId);
        String normalizedType = requiredText(
                itemType,
                "消息类型",
                32
        ).toUpperCase(Locale.ROOT);
        if (!ITEM_TYPES.contains(normalizedType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "消息类型不合法");
        }
        String normalizedItemNo = requiredText(itemNo, "消息编号", 128);
        LocalDateTime readAt = LocalDateTime.now(ZoneOffset.UTC);
        if ("BUSINESS".equals(normalizedType)) {
            if (messageMapper.markRead(
                    normalizedItemNo,
                    userId,
                    readAt
            ) != 1) {
                throw new BusinessException(ErrorCode.NOT_FOUND);
            }
        } else {
            AnnouncementRecord announcement =
                    announcementMapper.selectPublicByNo(
                            normalizedItemNo,
                            normalizeScene(scene),
                            positiveIdOrNull(villageId, "村庄编号不合法")
                    );
            if (announcement == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND);
            }
            announcementMapper.markRead(
                    announcement.getId(),
                    userId,
                    readAt
            );
        }
        return new ReadResult(normalizedType, normalizedItemNo, "READ", readAt);
    }

    private InboxItemView toItemView(InboxItemRecord item) {
        return new InboxItemView(
                item.getItemType(),
                item.getItemNo(),
                item.getTitle(),
                item.getContent(),
                item.getPublisherName(),
                item.getBusinessType(),
                item.getBusinessNo(),
                item.getLinkPath(),
                item.getReadStatus(),
                item.getCreatedAt(),
                item.getReadAt()
        );
    }

    private void requireActiveUser(long userId) {
        IdentityUser user = identityProfileService.currentUser(userId);
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private String normalizeScene(String value) {
        if (value == null || value.isBlank()) {
            return "GENERAL";
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!SCENES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "消息场景不合法");
        }
        return normalized;
    }

    private Long positiveIdOrNull(Long id, String message) {
        if (id == null) {
            return null;
        }
        if (id <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return id;
    }

    private String requiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return normalized;
    }

    public record InboxPage(
            long total,
            int page,
            int pageSize,
            List<InboxItemView> items
    ) {
    }

    public record InboxItemView(
            String itemType,
            String itemNo,
            String title,
            String content,
            String publisherName,
            String businessType,
            String businessNo,
            String linkPath,
            String readStatus,
            LocalDateTime createdAt,
            LocalDateTime readAt
    ) {
    }

    public record ReadResult(
            String itemType,
            String itemNo,
            String readStatus,
            LocalDateTime readAt
    ) {
    }
}
