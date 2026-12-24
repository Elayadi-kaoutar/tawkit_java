package com.mosquee.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Gere la creation des connexions JDBC vers la base SQLite.
 * Centralise l'URL JDBC et les PRAGMA indispensables a chaque ouverture de connexion.
 */
public class DatabaseManager {

    private final String jdbcUrl;

    /**
     * Cree un gestionnaire pointant vers un fichier SQLite donne.
     *
     * @param databasePath chemin du fichier (ex: "mosquee.db")
     */
    public DatabaseManager(String databasePath) {
        if (databasePath == null || databasePath.isBlank()) {
            throw new IllegalArgumentException("Le chemin de la base de donnees ne peut pas etre vide.");
        }
        this.jdbcUrl = "jdbc:sqlite:" + databasePath;
    }

    /**
     * Ouvre une nouvelle connexion SQLite et active les contraintes d'integrite.
     * L'appelant doit fermer cette connexion via try-with-resources.
     *
     * @return une connexion JDBC prete a l'emploi
     * @throws SQLException en cas d'erreur d'ouverture ou de configuration
     */
    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = connection.createStatement()) {
            // SQLite desactive les cles etrangeres par defaut sur chaque connexion.
            stmt.execute("PRAGMA foreign_keys = ON;");
            // Evite une erreur immediate si la base est brievement verrouillee.
            stmt.execute("PRAGMA busy_timeout = 3000;");
        }
        return connection;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }
}
