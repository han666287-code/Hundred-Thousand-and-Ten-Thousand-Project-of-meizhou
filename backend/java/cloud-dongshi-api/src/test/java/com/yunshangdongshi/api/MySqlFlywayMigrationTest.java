package com.yunshangdongshi.api;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
class MySqlFlywayMigrationTest {
    @Test
    void appliesBaselineToMysql84() {
        Path migrations = Path.of("..", "..", "..", "database", "migrations")
                .toAbsolutePath()
                .normalize();

        Flyway flyway = Flyway.configure()
                .dataSource(
                        System.getenv("MYSQL_TEST_URL"),
                        System.getenv("MYSQL_TEST_USERNAME"),
                        System.getenv("MYSQL_TEST_PASSWORD")
                )
                .locations("filesystem:" + migrations)
                .load();

        var result = flyway.migrate();

        assertTrue(result.success);
        var current = flyway.info().current();
        assertNotNull(current);
        assertEquals("26", current.getVersion().getVersion());
    }
}






