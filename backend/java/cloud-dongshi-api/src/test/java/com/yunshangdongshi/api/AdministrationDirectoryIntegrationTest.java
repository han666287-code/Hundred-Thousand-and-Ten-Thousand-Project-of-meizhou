package com.yunshangdongshi.api;

import com.jayway.jsonpath.JsonPath;
import com.yunshangdongshi.task.application.AsyncTaskService;
import com.yunshangdongshi.task.application.TaskFailureCategory;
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
import java.time.Duration;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:directory_integration;MODE=MySQL;DB_CLOSE_DELAY=-1",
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
class AdministrationDirectoryIntegrationTest {
    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AsyncTaskService asyncTaskService;

    private MockMvc mockMvc;
    private long villageOneId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity(springSecurityFilterChain))
                .build();
        jdbcTemplate.update("DELETE FROM village_manager_assignment");
        jdbcTemplate.update("DELETE FROM async_task_attempt");
        jdbcTemplate.update("DELETE FROM async_task");
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("DELETE FROM identity_session");
        jdbcTemplate.update("DELETE FROM identity_password_credential");
        jdbcTemplate.update("DELETE FROM identity_user");
        jdbcTemplate.update("DELETE FROM village");
        jdbcTemplate.update(
                "DELETE FROM sys_organization WHERE organization_code LIKE 'TEST-%'"
        );
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role WHERE role_code <> 'VILLAGE_MANAGER'
                )
                """);
        jdbcTemplate.update(
                "DELETE FROM org_role WHERE role_code <> 'VILLAGE_MANAGER'"
        );

        long organizationId = insertOrganization();
        villageOneId = insertVillage(
                organizationId, "TEST-VILLAGE-ONE", "测试一村"
        );
        insertVillage(
                organizationId, "TEST-VILLAGE-TWO", "测试二村"
        );

        long adminId = insertUser("USR-DIRECTORY-ADMIN", "目录管理员");
        insertCredential(adminId, "directory-admin");
        long adminRoleId = insertPlatformRole();
        grantAllPermissions(adminRoleId);
        grantRole(adminId, adminRoleId);
        grantPlatformScope(adminId);

        long managerId = insertUser("USR-DIRECTORY-MANAGER", "测试负责人");
        insertCredential(managerId, "directory-manager");
        long managerRoleId = roleId("VILLAGE_MANAGER");
        grantRole(managerId, managerRoleId);
        grantVillageScope(managerId, villageOneId);
        assignManager(managerId, managerRoleId, villageOneId);
    }

    @Test
    void platformAdminCanReadOrganizationsUserDirectoryAndAllVillages()
            throws Exception {
        String token = login("directory-admin", "StrongPass123!");

        mockMvc.perform(get("/api/v1/admin/organizations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].organizationCode")
                        .value("TEST-ORG"))
                .andExpect(jsonPath("$.data[0].organizationName")
                        .value("测试组织"));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("keyword", "MANAGER")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].userNo")
                        .value("USR-DIRECTORY-MANAGER"));

        mockMvc.perform(get("/api/v1/villages")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void villageManagerReadsOnlyAuthorizedVillageAndCannotSearchUsers()
            throws Exception {
        String token = login("directory-manager", "StrongPass123!");

        mockMvc.perform(get("/api/v1/villages")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].villageCode")
                        .value("TEST-VILLAGE-ONE"));

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void platformAdminCanSeeAndRetryFailedAsyncTasks() throws Exception {
        LocalDateTime now = asyncTaskService.now();
        AsyncTaskService.EnqueueResult enqueued =
                asyncTaskService.enqueue(
                        new AsyncTaskService.TaskCommand(
                                "API_TASK",
                                "api-task-1",
                                null,
                                null,
                                null,
                                10,
                                1,
                                now.minusSeconds(1),
                                "api-task-idem",
                                null
                        )
                );
        var claimed = asyncTaskService.claimNext(
                "api-test-worker",
                Duration.ofSeconds(30),
                now
        );
        asyncTaskService.recordFailure(
                claimed.taskNo(),
                claimed.leaseToken(),
                TaskFailureCategory.NON_RETRYABLE,
                "API_TEST_FAILURE",
                "测试失败",
                now,
                Duration.ofSeconds(1)
        );
        String token = login("directory-admin", "StrongPass123!");

        mockMvc.perform(get("/api/v1/admin/async-tasks")
                        .param("status", "FAILED")
                        .param("taskType", "API_TASK")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].task.taskNo")
                        .value(enqueued.task().taskNo()))
                .andExpect(jsonPath("$.data[0].latestAttempt.errorType")
                        .value("API_TEST_FAILURE"));

        mockMvc.perform(post(
                        "/api/v1/admin/async-tasks/"
                                + enqueued.task().taskNo()
                                + "/retry")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("""
                                {"reason":"管理员确认重试"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.task.status").value("PENDING"))
                .andExpect(jsonPath("$.data.task.maxAttempts").value(2));
    }

    private String login(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }

    private long insertOrganization() {
        jdbcTemplate.update("""
                INSERT INTO sys_organization(
                    organization_code, organization_name, organization_type, status
                ) VALUES ('TEST-ORG', '测试组织', 'GOVERNMENT', 'ENABLED')
                """);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM sys_organization WHERE organization_code = 'TEST-ORG'",
                Long.class
        );
    }

    private long insertVillage(
            long organizationId,
            String code,
            String name
    ) {
        jdbcTemplate.update("""
                INSERT INTO village(
                    village_code, village_name, organization_id, status
                ) VALUES (?, ?, ?, 'ENABLED')
                """, code, name, organizationId);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM village WHERE village_code = ?",
                Long.class,
                code
        );
    }

    private long insertUser(String userNo, String nickname) {
        jdbcTemplate.update("""
                INSERT INTO identity_user(user_no, nickname, status)
                VALUES (?, ?, 'ACTIVE')
                """, userNo, nickname);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM identity_user WHERE user_no = ?",
                Long.class,
                userNo
        );
    }

    private void insertCredential(long userId, String username) {
        jdbcTemplate.update("""
                INSERT INTO identity_password_credential(
                    user_id, username, password_hash, status
                ) VALUES (?, ?, ?, 'ACTIVE')
                """, userId, username, passwordEncoder.encode("StrongPass123!"));
    }

    private long insertPlatformRole() {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('DIRECTORY_ADMIN', '目录管理测试角色', 'ACTIVE')
                """);
        return roleId("DIRECTORY_ADMIN");
    }

    private long roleId(String roleCode) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = ?",
                Long.class,
                roleCode
        );
    }

    private void grantAllPermissions(long roleId) {
        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                """, roleId);
    }

    private void grantRole(long userId, long roleId) {
        jdbcTemplate.update("""
                INSERT INTO org_user_role(
                    user_id, role_id, granted_by, effective_from, status
                ) VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, effectiveFrom());
    }

    private void grantPlatformScope(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type,
                    permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """, userId, effectiveFrom());
    }

    private void grantVillageScope(long userId, long villageId) {
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type,
                    target_village_id, permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'VILLAGE', ?, NULL, 'ALLOW', ?)
                """, userId, villageId, effectiveFrom());
    }

    private void assignManager(long userId, long roleId, long villageId) {
        jdbcTemplate.update("""
                INSERT INTO village_manager_assignment(
                    village_id, village_manager_assignment_no, user_id,
                    role_id, effective_from, status, changed_by, change_reason
                ) VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, '目录测试授权')
                """,
                villageId,
                "VMA-DIRECTORY-" + userId + "-" + villageId,
                userId,
                roleId,
                effectiveFrom(),
                userId
        );
    }

    private LocalDateTime effectiveFrom() {
        return LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1);
    }
}
