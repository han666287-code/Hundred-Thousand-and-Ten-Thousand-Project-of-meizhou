package com.yunshangdongshi.infrastructure.storage;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;

import java.net.URI;
import java.time.Duration;

public class UnavailableObjectStorageAdapter implements ObjectStoragePort {
    @Override
    public URI createUploadUrl(String objectKey, String contentType, Duration ttl) {
        throw unavailable();
    }

    @Override
    public StoredObject read(String objectKey) {
        throw unavailable();
    }

    @Override
    public URI createDownloadUrl(String objectKey, Duration ttl) {
        throw unavailable();
    }

    private BusinessException unavailable() {
        return new BusinessException(ErrorCode.CONFLICT, "对象存储尚未配置");
    }
}
