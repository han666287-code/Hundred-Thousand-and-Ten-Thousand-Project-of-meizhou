package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.identity.configuration.IdentitySecurityProperties;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class PhoneCryptoServiceTest {
    private final PhoneCryptoService service = new PhoneCryptoService(
            new IdentitySecurityProperties(
                    Base64.getEncoder().encodeToString(
                            "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8)
                    ),
                    "0123456789abcdef0123456789abcdef"
            )
    );

    @Test
    void encryptsWithRandomIvAndHashesDeterministically() {
        byte[] first = service.encrypt("13800138000");
        byte[] second = service.encrypt("13800138000");

        assertNotEquals(new String(first, StandardCharsets.ISO_8859_1),
                new String(second, StandardCharsets.ISO_8859_1));
        assertFalse(new String(first, StandardCharsets.ISO_8859_1).contains("13800138000"));
        assertEquals(service.hash("13800138000"), service.hash("13800138000"));
    }
}
