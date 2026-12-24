package com.yunshangdongshi.infrastructure.storage;

import java.net.URI;
import java.time.Duration;

public interface ObjectStoragePort {
    URI createUploadUrl(String objectKey, String contentType, Duration ttl);

    StoredObject read(String objectKey);

    URI createDownloadUrl(String objectKey, Duration ttl);

    record StoredObject(byte[] content, String contentType) {
    }
}
