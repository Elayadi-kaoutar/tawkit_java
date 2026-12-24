package com.mosquee.dao;

import com.mosquee.model.AsrMethod;
import com.mosquee.model.CalculationMethodRule;
import com.mosquee.model.HighLatitudeRule;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO de la table calculation_method (methodes de calcul parametrables en base).
 */
public class CalculationMethodDao {

    private final DatabaseManager databaseManager;

    public CalculationMethodDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<CalculationMethodRule> findAll() {
        String sql = """
                SELECT code, display_name, fajr_angle, isha_angle, isha_fixed_minutes,
                       maghrib_angle, dhuhr_offset_min, maghrib_offset_min,
                       default_asr_method, high_latitude_rule
                FROM calculation_method
                ORDER BY CASE WHEN code = 'MOROCCO' THEN 0 ELSE 1 END, display_name
                """;
        List<CalculationMethodRule> list = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des methodes de calcul.", e);
        }
    }

    public Optional<CalculationMethodRule> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String sql = """
                SELECT code, display_name, fajr_angle, isha_angle, isha_fixed_minutes,
                       maghrib_angle, dhuhr_offset_min, maghrib_offset_min,
                       default_asr_method, high_latitude_rule
                FROM calculation_method
                WHERE code = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture de la methode : " + code, e);
        }
    }

    public void upsert(CalculationMethodRule rule) {
        String sql = """
                INSERT INTO calculation_method (
                    code, display_name, fajr_angle, isha_angle, isha_fixed_minutes,
                    maghrib_angle, dhuhr_offset_min, maghrib_offset_min,
                    default_asr_method, high_latitude_rule
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(code) DO UPDATE SET
                    display_name = excluded.display_name,
                    fajr_angle = excluded.fajr_angle,
                    isha_angle = excluded.isha_angle,
                    isha_fixed_minutes = excluded.isha_fixed_minutes,
                    maghrib_angle = excluded.maghrib_angle,
                    dhuhr_offset_min = excluded.dhuhr_offset_min,
                    maghrib_offset_min = excluded.maghrib_offset_min,
                    default_asr_method = excluded.default_asr_method,
                    high_latitude_rule = excluded.high_latitude_rule
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rule.code().trim().toUpperCase());
            ps.setString(2, rule.displayName());
            ps.setDouble(3, rule.fajrAngle());
            ps.setDouble(4, rule.ishaAngle());
            if (rule.ishaFixedMinutes() != null) {
                ps.setInt(5, rule.ishaFixedMinutes());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setDouble(6, rule.maghribAngle());
            ps.setInt(7, rule.dhuhrOffsetMin());
            ps.setInt(8, rule.maghribOffsetMin());
            ps.setString(9, rule.defaultAsrMethod().name());
            ps.setString(10, rule.highLatitudeRule().name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la sauvegarde de la methode : " + rule.code(), e);
        }
    }

    private CalculationMethodRule mapRow(ResultSet rs) throws SQLException {
        int fixedRaw = rs.getInt("isha_fixed_minutes");
        Integer fixedMin = rs.wasNull() ? null : fixedRaw;
        return new CalculationMethodRule(
                rs.getString("code"),
                rs.getString("display_name"),
                rs.getDouble("fajr_angle"),
                rs.getDouble("isha_angle"),
                fixedMin,
                rs.getDouble("maghrib_angle"),
                rs.getInt("dhuhr_offset_min"),
                rs.getInt("maghrib_offset_min"),
                AsrMethod.valueOf(rs.getString("default_asr_method")),
                HighLatitudeRule.valueOf(rs.getString("high_latitude_rule"))
        );
    }
}
