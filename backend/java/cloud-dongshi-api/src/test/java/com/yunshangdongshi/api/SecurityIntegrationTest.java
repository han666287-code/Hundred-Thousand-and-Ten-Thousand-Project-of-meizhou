package com.yunshangdongshi.api;

import com.yunshangdongshi.api.system.HealthController;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:security_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "app.security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.security.jwt.issuer=test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.security.jwt.refresh-token-ttl=P7D",
        "app.security.phone.encryption-key-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.security.phone.hmac-key=0123456789abcdef0123456789abcdef"
})
class SecurityIntegrationTest {
    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new HealthController())
                .apply(springSecurity(springSecurityFilterChain))
                .build();
    }

    @Test
    void allowsAnonymousHealthRequest() throws Exception {
        mockMvc.perform(get("/api/v1/system/health"))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsUnauthenticatedProtectedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/protected"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void allowsSignedPaymentCallbacksToReachControllerLayer() throws Exception {
        mockMvc.perform(post("/api/v1/payments/callback"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/payments/refund-callback"))
                .andExpect(status().isNotFound());
    }
}
