package com.yunshangdongshi.api;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlywayMigrationTest {
    @Test
    void appliesBaselineMigration() {
        Path migrations = Path.of("..", "..", "..", "database", "migrations")
                .toAbsolutePath()
                .normalize();
        assertTrue(Files.isDirectory(migrations));

        var result = Flyway.configure()
                .dataSource("jdbc:h2:mem:flyway_baseline;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "")
                .locations("filesystem:" + migrations)
                .load()
                .migrate();

        assertEquals(39, result.migrationsExecuted);
        assertEquals("39", result.targetSchemaVersion);
    }
}






