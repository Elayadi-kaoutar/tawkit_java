package com.mosquee.config;

import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseInitializerTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldCreateAllTablesAndSeedDefaultData() throws SQLException {
        Path dbFile = tempDir.resolve("test-mosquee.db");
        DatabaseManager manager = new DatabaseManager(dbFile.toString());
        DatabaseInitializer initializer = new DatabaseInitializer(manager);

        initializer.initialize();

        try (Connection conn = manager.getConnection()) {
            Set<String> tables = fetchTableNames(conn);
            assertTrue(tables.contains("admin"));
            assertTrue(tables.contains("setting"));
            assertTrue(tables.contains("iqama_rule"));
            assertTrue(tables.contains("content_item"));
            assertTrue(tables.contains("announcement"));
            assertTrue(tables.contains("audit_log"));

            assertEquals(6, countRows(conn, "iqama_rule"));
            assertTrue(countRows(conn, "setting") >= 20);
        }
    }

    @Test
    void shouldBeIdempotentWhenInitializedTwice() throws SQLException {
        Path dbFile = tempDir.resolve("test-idempotent.db");
        DatabaseManager manager = new DatabaseManager(dbFile.toString());
        DatabaseInitializer initializer = new DatabaseInitializer(manager);

        initializer.initialize();
        int initialSettingsCount;
        try (Connection conn = manager.getConnection()) {
            initialSettingsCount = countRows(conn, "setting");
        }

        // Un second appel ne doit ni echouer ni dupliquer les lignes.
        initializer.initialize();

        try (Connection conn = manager.getConnection()) {
            assertEquals(initialSettingsCount, countRows(conn, "setting"));
            assertEquals(6, countRows(conn, "iqama_rule"));
        }
    }

    @Test
    void shouldEnforceSingleAdminConstraint() throws SQLException {
        Path dbFile = tempDir.resolve("test-single-admin.db");
        DatabaseManager manager = new DatabaseManager(dbFile.toString());
        new DatabaseInitializer(manager).initialize();

        String insertSecondAdmin = """
                INSERT INTO admin (id, username, password_hash, password_salt, created_at, updated_at)
                VALUES (2, 'autre_admin', 'hash', 'salt', datetime('now'), datetime('now'))
                """;

        try (Connection conn = manager.getConnection();
             PreparedStatement ps = conn.prepareStatement(insertSecondAdmin)) {
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }

    @Test
    void shouldRejectAnnouncementWithEndDateBeforeStartDate() throws SQLException {
        Path dbFile = tempDir.resolve("test-announcement-check.db");
        DatabaseManager manager = new DatabaseManager(dbFile.toString());
        new DatabaseInitializer(manager).initialize();

        String badAnnouncement = """
                INSERT INTO announcement (title, body, start_date, end_date, created_at)
                VALUES ('Test', 'Contenu', '2026-05-10', '2026-05-01', datetime('now'))
                """;

        try (Connection conn = manager.getConnection();
             PreparedStatement ps = conn.prepareStatement(badAnnouncement)) {
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }

    private Set<String> fetchTableNames(Connection conn) throws SQLException {
        Set<String> names = new HashSet<>();
        String sql = "SELECT name FROM sqlite_master WHERE type = 'table'";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        }
        return names;
    }

    private int countRows(Connection conn, String tableName) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
