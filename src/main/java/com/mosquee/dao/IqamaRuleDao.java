package com.mosquee.dao;

import com.mosquee.model.IqamaMode;
import com.mosquee.model.IqamaRule;
import com.mosquee.model.PrayerName;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * DAO de la table iqama_rule.
 */
public class IqamaRuleDao {

    private final DatabaseManager databaseManager;

    public IqamaRuleDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Map<PrayerName, IqamaRule> findAll() {
        String sql = "SELECT prayer_name, mode, offset_minutes, fixed_time, updated_at FROM iqama_rule";
        Map<PrayerName, IqamaRule> rules = new EnumMap<>(PrayerName.class);
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                IqamaRule rule = mapRow(rs);
                rules.put(rule.prayerName(), rule);
            }
            return rules;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des regles d'iqama.", e);
        }
    }

    public Optional<IqamaRule> findByPrayer(PrayerName prayer) {
        String sql = "SELECT prayer_name, mode, offset_minutes, fixed_time, updated_at FROM iqama_rule WHERE prayer_name = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prayer.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture de la regle d'iqama pour " + prayer, e);
        }
    }

    public void upsert(IqamaRule rule) {
        String sql = """
                INSERT INTO iqama_rule (prayer_name, mode, offset_minutes, fixed_time, updated_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(prayer_name) DO UPDATE SET
                    mode = excluded.mode,
                    offset_minutes = excluded.offset_minutes,
                    fixed_time = excluded.fixed_time,
                    updated_at = excluded.updated_at
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rule.prayerName().name());
            ps.setString(2, rule.mode().name());
            ps.setInt(3, rule.offsetMinutes());
            ps.setString(4, rule.fixedTime() != null ? rule.fixedTime().toString() : null);
            ps.setString(5, Instant.now().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la sauvegarde de la regle d'iqama : " + rule.prayerName(), e);
        }
    }

    private IqamaRule mapRow(ResultSet rs) throws SQLException {
        String fixedTimeStr = rs.getString("fixed_time");
        LocalTime fixedTime = (fixedTimeStr == null || fixedTimeStr.isBlank())
                ? null
                : LocalTime.parse(fixedTimeStr);
        return new IqamaRule(
                PrayerName.valueOf(rs.getString("prayer_name")),
                IqamaMode.valueOf(rs.getString("mode")),
                rs.getInt("offset_minutes"),
                fixedTime,
                rs.getString("updated_at")
        );
    }
}
