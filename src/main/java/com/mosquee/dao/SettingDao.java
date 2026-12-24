package com.mosquee.dao;

import com.mosquee.model.SettingEntry;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DAO de la table setting (parametres cle / valeur).
 */
public class SettingDao {

    private final DatabaseManager databaseManager;

    public SettingDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Map<String, String> findAllAsMap() {
        String sql = "SELECT setting_key, setting_value FROM setting ORDER BY setting_key";
        Map<String, String> settings = new LinkedHashMap<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                settings.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }
            return settings;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des parametres.", e);
        }
    }

    public List<SettingEntry> findAllEntries() {
        String sql = "SELECT setting_key, setting_value, description, updated_at FROM setting ORDER BY setting_key";
        List<SettingEntry> entries = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                entries.add(new SettingEntry(
                        rs.getString("setting_key"),
                        rs.getString("setting_value"),
                        rs.getString("description"),
                        rs.getString("updated_at")
                ));
            }
            return entries;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture detaillee des parametres.", e);
        }
    }

    public Optional<String> findByKey(String key) {
        String sql = "SELECT setting_value FROM setting WHERE setting_key = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString("setting_value")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture du parametre : " + key, e);
        }
    }

    public void upsert(String key, String value, String description) {
        String sql = """
                INSERT INTO setting (setting_key, setting_value, description, updated_at)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(setting_key) DO UPDATE SET
                    setting_value = excluded.setting_value,
                    description = COALESCE(excluded.description, setting.description),
                    updated_at = excluded.updated_at
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.setString(3, description);
            ps.setString(4, Instant.now().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la sauvegarde du parametre : " + key, e);
        }
    }

    public void upsertAll(Map<String, String> values) {
        String sql = """
                INSERT INTO setting (setting_key, setting_value, description, updated_at)
                VALUES (?, ?, NULL, ?)
                ON CONFLICT(setting_key) DO UPDATE SET
                    setting_value = excluded.setting_value,
                    updated_at = excluded.updated_at
                """;
        String now = Instant.now().toString();
        try (Connection conn = databaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Map.Entry<String, String> entry : values.entrySet()) {
                    ps.setString(1, entry.getKey());
                    ps.setString(2, entry.getValue());
                    ps.setString(3, now);
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la sauvegarde groupee des parametres.", e);
        }
    }
}
