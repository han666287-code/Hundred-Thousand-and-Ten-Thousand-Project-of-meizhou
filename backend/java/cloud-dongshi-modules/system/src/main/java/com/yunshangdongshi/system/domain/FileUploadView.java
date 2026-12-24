package com.yunshangdongshi.system.domain;

import java.net.URI;
import java.time.LocalDateTime;

public record FileUploadView(
        String uploadNo,
        URI uploadUrl,
        LocalDateTime expiresAt
) {
}
