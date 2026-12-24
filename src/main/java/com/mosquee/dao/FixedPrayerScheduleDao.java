package com.mosquee.dao;

import com.mosquee.model.FixedScheduleEntry;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * DAO de la table fixed_prayer_schedule (horaires fixes annuels importes).
 */
public class FixedPrayerScheduleDao {

    private final DatabaseManager databaseManager;

    public FixedPrayerScheduleDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Optional<FixedScheduleEntry> findByDate(LocalDate date) {
        String sql = """
                SELECT schedule_date, fajr, chourouq, dhuhr, asr, maghrib, isha, source_label
                FROM fixed_prayer_schedule
                WHERE schedule_date = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, date.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture de l'horaire fixe pour : " + date, e);
        }
    }

    public int upsertBatch(List<FixedScheduleEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return 0;
        }
        String sql = """
                INSERT INTO fixed_prayer_schedule (schedule_date, fajr, chourouq, dhuhr, asr, maghrib, isha, source_label)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(schedule_date) DO UPDATE SET
                    fajr = excluded.fajr,
                    chourouq = excluded.chourouq,
                    dhuhr = excluded.dhuhr,
                    asr = excluded.asr,
                    maghrib = excluded.maghrib,
                    isha = excluded.isha,
                    source_label = excluded.source_label
                """;
        try (Connection conn = databaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (FixedScheduleEntry e : entries) {
                    ps.setString(1, e.scheduleDate().toString());
                    ps.setString(2, e.fajr().toString());
                    ps.setString(3, e.chourouq().toString());
                    ps.setString(4, e.dhuhr().toString());
                    ps.setString(5, e.asr().toString());
                    ps.setString(6, e.maghrib().toString());
                    ps.setString(7, e.isha().toString());
                    ps.setString(8, e.sourceLabel());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
            return entries.size();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de l'import des horaires fixes.", e);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM fixed_prayer_schedule";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors du comptage des horaires fixes.", e);
        }
    }

    public void deleteAll() {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM fixed_prayer_schedule")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la suppression des horaires fixes.", e);
        }
    }

    private FixedScheduleEntry mapRow(ResultSet rs) throws SQLException {
        return new FixedScheduleEntry(
                LocalDate.parse(rs.getString("schedule_date")),
                LocalTime.parse(rs.getString("fajr")),
                LocalTime.parse(rs.getString("chourouq")),
                LocalTime.parse(rs.getString("dhuhr")),
                LocalTime.parse(rs.getString("asr")),
                LocalTime.parse(rs.getString("maghrib")),
                LocalTime.parse(rs.getString("isha")),
                rs.getString("source_label")
        );
    }
}
