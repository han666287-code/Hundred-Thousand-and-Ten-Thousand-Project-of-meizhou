package com.yunshangdongshi.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
        String endpoint,
        String accessKey,
        String secretKey,
        String bucket,
        String region,
        Boolean autoCreateBucket
) {
    public boolean configured() {
        return endpoint != null && !endpoint.isBlank()
                && accessKey != null && !accessKey.isBlank()
                && secretKey != null && !secretKey.isBlank()
                && bucket != null && !bucket.isBlank();
    }

    public boolean autoCreateBucketEnabled() {
        if (autoCreateBucket != null) {
            return autoCreateBucket;
        }
        if (!configured()) {
            return false;
        }
        try {
            String host = URI.create(endpoint).getHost();
            return "127.0.0.1".equals(host)
                    || "localhost".equalsIgnoreCase(host)
                    || "::1".equals(host)
                    || "0:0:0:0:0:0:0:1".equals(host);
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
