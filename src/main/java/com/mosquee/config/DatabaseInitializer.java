package com.mosquee.config;

import com.mosquee.util.DatabaseManager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Initialise la structure SQLite, les donnees initiales et applique les migrations SQL versionnees
 * (table schema_version) sans jamais detruire les donnees d'une base existante.
 */
public class DatabaseInitializer {

    private static final String SCHEMA_RESOURCE = "/sql/schema.sql";
    private static final String INIT_DATA_RESOURCE = "/sql/init_data.sql";

    private record Migration(int version, String description, String resourcePath) {
    }

    private static final List<Migration> MIGRATIONS = List.of(
            new Migration(1, "Baseline schema", "/sql/migrations/V1__baseline.sql"),
            new Migration(2, "i18n languages and translations", "/sql/migrations/V2__i18n_and_fonts.sql"),
            new Migration(3, "World methods, countries, cities, fixed schedules", "/sql/migrations/V3__world_methods_countries_cities.sql"),
            new Migration(4, "Morocco cities and world seed", "/sql/migrations/V4__morocco_and_world_seed.sql"),
            new Migration(5, "Tawkit features (profiles, audio, sleep, slideshow, weather, shortcuts)", "/sql/migrations/V5__tawkit_features.sql")
    );

    private final DatabaseManager databaseManager;

    public DatabaseInitializer(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Execute la creation des tables de base puis chaque migration non encore appliquee.
     * Methode idempotente et transactionnelle.
     */
    public void initialize() {
        String schemaSql = loadResource(SCHEMA_RESOURCE);
        String initDataSql = loadResource(INIT_DATA_RESOURCE);

        try (Connection connection = databaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                executeScript(connection, schemaSql);
                executeScript(connection, initDataSql);
                ensureSchemaVersionTable(connection);
                applyPendingMigrations(connection);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw new IllegalStateException("Echec de l'initialisation/migration SQL, rollback effectue.", e);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'ouvrir la base SQLite pour l'initialiser.", e);
        }
    }

    private void ensureSchemaVersionTable(Connection connection) throws SQLException {
        String sql = """
                CREATE TABLE IF NOT EXISTS schema_version (
                    version INTEGER PRIMARY KEY,
                    description TEXT NOT NULL,
                    applied_at TEXT NOT NULL
                )
                """;
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        }
    }

    private void applyPendingMigrations(Connection connection) throws SQLException {
        int currentVersion = getCurrentVersion(connection);
        for (Migration migration : MIGRATIONS) {
            if (migration.version() <= currentVersion) {
                continue;
            }
            String script = loadResource(migration.resourcePath());
            executeScript(connection, script);
            recordMigration(connection, migration);
        }
    }

    private int getCurrentVersion(Connection connection) throws SQLException {
        String sql = "SELECT COALESCE(MAX(version), 0) FROM schema_version";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private void recordMigration(Connection connection, Migration migration) throws SQLException {
        String sql = "INSERT INTO schema_version (version, description, applied_at) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, migration.version());
            ps.setString(2, migration.description());
            ps.setString(3, Instant.now().toString());
            ps.executeUpdate();
        }
    }

    private void executeScript(Connection connection, String sqlScript) throws SQLException {
        List<String> statements = parseSqlStatements(sqlScript);
        try (Statement stmt = connection.createStatement()) {
            for (String sql : statements) {
                stmt.execute(sql);
            }
        }
    }

    /**
     * Decoupe un script SQL en instructions en respectant les chaines entre apostrophes.
     */
    private List<String> parseSqlStatements(String sqlScript) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : sqlScript.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--") && !trimmed.isEmpty()) {
                withoutComments.append(line).append('\n');
            }
        }

        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        String text = withoutComments.toString();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\'') {
                // Gere l'echappement SQLite '' a l'interieur d'une chaine.
                if (inQuotes && i + 1 < text.length() && text.charAt(i + 1) == '\'') {
                    current.append("''");
                    i++;
                    continue;
                }
                inQuotes = !inQuotes;
                current.append(c);
            } else if (c == ';' && !inQuotes) {
                String clean = current.toString().trim();
                if (!clean.isEmpty()) {
                    statements.add(clean);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            statements.add(tail);
        }
        return statements;
    }

    private String loadResource(String resourcePath) {
        try (InputStream input = DatabaseInitializer.class.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalStateException("Script SQL introuvable dans les ressources : " + resourcePath);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erreur de lecture du script SQL : " + resourcePath, e);
        }
    }
}
