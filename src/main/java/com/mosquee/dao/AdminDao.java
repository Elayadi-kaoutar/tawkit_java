package com.mosquee.dao;

import com.mosquee.model.Admin;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;

/**
 * DAO de la table admin (administrateur unique, id = 1).
 */
public class AdminDao {

    private final DatabaseManager databaseManager;

    public AdminDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Optional<Admin> findAdmin() {
        String sql = """
                SELECT id, username, password_hash, password_salt, failed_attempts, locked_until, created_at, updated_at
                FROM admin
                WHERE id = 1
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture du compte administrateur.", e);
        }
    }

    public void createAdmin(String username, String passwordHash, String passwordSalt, Instant now) {
        String sql = """
                INSERT INTO admin (id, username, password_hash, password_salt, failed_attempts, locked_until, created_at, updated_at)
                VALUES (1, ?, ?, ?, 0, NULL, ?, ?)
                """;
        String isoNow = now.toString();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, passwordSalt);
            ps.setString(4, isoNow);
            ps.setString(5, isoNow);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la creation de l'administrateur.", e);
        }
    }

    public void updatePassword(String passwordHash, String passwordSalt, Instant now) {
        String sql = """
                UPDATE admin
                SET password_hash = ?, password_salt = ?, failed_attempts = 0, locked_until = NULL, updated_at = ?
                WHERE id = 1
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, passwordSalt);
            ps.setString(3, now.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la mise a jour du mot de passe administrateur.", e);
        }
    }

    public void updateLoginAttemptState(int failedAttempts, Instant lockedUntil, Instant now) {
        String sql = """
                UPDATE admin
                SET failed_attempts = ?, locked_until = ?, updated_at = ?
                WHERE id = 1
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, failedAttempts);
            ps.setString(2, lockedUntil != null ? lockedUntil.toString() : null);
            ps.setString(3, now.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la mise a jour des tentatives de connexion.", e);
        }
    }

    private Admin mapRow(ResultSet rs) throws SQLException {
        String lockedStr = rs.getString("locked_until");
        Instant lockedUntil = (lockedStr == null || lockedStr.isBlank()) ? null : Instant.parse(lockedStr);
        return new Admin(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("password_salt"),
                rs.getInt("failed_attempts"),
                lockedUntil,
                rs.getString("created_at"),
                rs.getString("updated_at")
        );
    }
}
