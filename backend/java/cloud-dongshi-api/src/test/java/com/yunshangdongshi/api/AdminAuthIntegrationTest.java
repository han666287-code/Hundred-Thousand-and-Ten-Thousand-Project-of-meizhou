package com.yunshangdongshi.api;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:auth_integration;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=filesystem:../../../database/migrations",
                "app.security.jwt.secret=0123456789abcdef0123456789abcdef",
                "app.security.jwt.issuer=test",
                "app.security.jwt.access-token-ttl=PT15M",
                "app.security.jwt.refresh-token-ttl=P7D",
                "app.security.phone.encryption-key-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                "app.security.phone.hmac-key=0123456789abcdef0123456789abcdef"
        }
)
class AdminAuthIntegrationTest {
    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity(springSecurityFilterChain))
                .build();
        jdbcTemplate.update("DELETE FROM identity_session");
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("DELETE FROM identity_password_credential");
        jdbcTemplate.update("DELETE FROM identity_user");
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role WHERE role_code <> 'VILLAGE_MANAGER'
                )
                """);
        jdbcTemplate.update(
                "DELETE FROM org_role WHERE role_code <> 'VILLAGE_MANAGER'"
        );
        Long userId = insertUser();
        insertCredential(userId);
        Long roleId = insertRole();
        jdbcTemplate.update("""
                INSERT INTO org_user_role(user_id, role_id, granted_by, effective_from, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, LocalDateTime.now(ZoneOffset.UTC));
        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                """, roleId);
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """, userId, LocalDateTime.now(ZoneOffset.UTC));
    }

    @Test
    void adminLoginAndPermissionLookupWork() throws Exception {
        String loginBody = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"admin","password":"StrongPass123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(loginBody, "$.data.accessToken");

        mockMvc.perform(get("/api/v1/users/me/permissions")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void logoutInvalidatesAccessAndRefreshTokens() throws Exception {
        String loginBody = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"admin","password":"StrongPass123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(loginBody, "$.data.accessToken");
        String refreshToken = JsonPath.read(loginBody, "$.data.refreshToken");

        mockMvc.perform(post("/api/v1/auth/admin/logout")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me/permissions")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/admin/refresh")
                        .contentType("application/json")
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingOrInvalidRequestParametersReturnBadRequest() throws Exception {
        String loginBody = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"admin","password":"StrongPass123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(loginBody, "$.data.accessToken");

        mockMvc.perform(get("/api/v1/admin/teacher-wallet-exceptions")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));

        mockMvc.perform(get("/api/v1/admin/teacher-wallet-exceptions")
                        .param("organizationId", "not-a-number")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    @Test
    void unknownRouteReturnsNotFoundInsteadOfInternalServerError() throws Exception {
        String loginBody = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"admin","password":"StrongPass123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(loginBody, "$.data.accessToken");

        mockMvc.perform(get("/api/v1/auth/admin/not-registered")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COMMON_404"));
    }

    @Test
    void protocolErrorsDoNotFallThroughToInternalServerError() throws Exception {
        String loginBody = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"admin","password":"StrongPass123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(loginBody, "$.data.accessToken");

        mockMvc.perform(post("/api/v1/admin/teacher-wallet-issues/preview")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));

        mockMvc.perform(delete("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("COMMON_405"));
    }

    private Long insertUser() {
        jdbcTemplate.update("""
                INSERT INTO identity_user(user_no, nickname, status)
                VALUES ('USR-TEST-ADMIN', '管理员', 'ACTIVE')
                """);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM identity_user WHERE user_no = 'USR-TEST-ADMIN'", Long.class
        );
    }

    private void insertCredential(Long userId) {
        jdbcTemplate.update("""
                INSERT INTO identity_password_credential(user_id, username, password_hash, status)
                VALUES (?, 'admin', ?, 'ACTIVE')
                """, userId, passwordEncoder.encode("StrongPass123!"));
    }

    private Long insertRole() {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('TEST_ADMIN', '测试管理员', 'ACTIVE')
                """);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = 'TEST_ADMIN'", Long.class
        );
    }
}
