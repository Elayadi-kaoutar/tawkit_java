package com.mosquee.dao;

import com.mosquee.model.AuditLog;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la table audit_log (historique des modifications).
 */
public class AuditLogDao {

    private final DatabaseManager databaseManager;

    public AuditLogDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void insert(AuditLog log) {
        String sql = """
                INSERT INTO audit_log (actor, action, entity_type, entity_id, old_value, new_value, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, log.actor());
            ps.setString(2, log.action());
            ps.setString(3, log.entityType());
            ps.setString(4, log.entityId());
            ps.setString(5, log.oldValue());
            ps.setString(6, log.newValue());
            ps.setString(7, log.createdAt() != null ? log.createdAt() : Instant.now().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de l'ecriture dans le journal d'audit.", e);
        }
    }

    public List<AuditLog> findRecent(int limit) {
        String sql = """
                SELECT id, actor, action, entity_type, entity_id, old_value, new_value, created_at
                FROM audit_log
                ORDER BY id DESC
                LIMIT ?
                """;
        List<AuditLog> logs = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(new AuditLog(
                            rs.getLong("id"),
                            rs.getString("actor"),
                            rs.getString("action"),
                            rs.getString("entity_type"),
                            rs.getString("entity_id"),
                            rs.getString("old_value"),
                            rs.getString("new_value"),
                            rs.getString("created_at")
                    ));
                }
            }
            return logs;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture du journal d'audit.", e);
        }
    }
}
