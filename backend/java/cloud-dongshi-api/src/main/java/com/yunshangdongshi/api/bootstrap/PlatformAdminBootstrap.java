package com.yunshangdongshi.api.bootstrap;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Component
public class PlatformAdminBootstrap implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public PlatformAdminBootstrap(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String username = System.getenv("BOOTSTRAP_ADMIN_USERNAME");
        String password = System.getenv("BOOTSTRAP_ADMIN_PASSWORD");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return;
        }
        List<Long> existing = jdbcTemplate.query(
                "SELECT id FROM identity_password_credential WHERE username = ?",
                (rs, rowNum) -> rs.getLong(1),
                username
        );
        if (!existing.isEmpty()) {
            return;
        }

        long organizationId = organizationId();
        long userId = insertUser();
        jdbcTemplate.update(
                "INSERT INTO identity_password_credential(user_id, username, password_hash, status) VALUES (?, ?, ?, 'ACTIVE')",
                userId, username, passwordEncoder.encode(password)
        );
        long roleId = roleId();
        jdbcTemplate.update(
                "INSERT INTO org_user_role(user_id, role_id, granted_by, effective_from, status) VALUES (?, ?, ?, ?, 'ACTIVE')",
                userId, roleId, userId, now()
        );
        jdbcTemplate.update("""
                INSERT IGNORE INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                """, roleId);
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """, userId, now());
        jdbcTemplate.update("""
                INSERT INTO org_membership(
                    user_id, organization_id, membership_type, status, effective_from
                ) VALUES (?, ?, 'PLATFORM_ADMIN', 'ACTIVE', ?)
                """, userId, organizationId, now());
    }

    private long organizationId() {
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM sys_organization WHERE organization_code = 'PLATFORM'",
                (rs, rowNum) -> rs.getLong(1)
        );
        if (!ids.isEmpty()) {
            return ids.get(0);
        }
        return insertAndReturnId("""
                INSERT INTO sys_organization(organization_code, organization_name, organization_type, status)
                VALUES ('PLATFORM', '云上东石平台', 'PLATFORM', 'ENABLED')
                """);
    }

    private long roleId() {
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM org_role WHERE role_code = 'PLATFORM_ADMIN'",
                (rs, rowNum) -> rs.getLong(1)
        );
        if (!ids.isEmpty()) {
            return ids.get(0);
        }
        return insertAndReturnId("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('PLATFORM_ADMIN', '平台管理员', 'ACTIVE')
                """);
    }

    private long insertUser() {
        return insertAndReturnId("""
                INSERT INTO identity_user(user_no, nickname, status)
                VALUES (?, '平台管理员', 'ACTIVE')
                """, "USR-" + UUID.randomUUID());
    }

    private long insertAndReturnId(String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
