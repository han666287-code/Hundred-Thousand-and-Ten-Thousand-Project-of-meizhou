package com.yunshangdongshi.identity.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.phone")
public record IdentitySecurityProperties(
        String encryptionKeyBase64,
        String hmacKey
) {
}
