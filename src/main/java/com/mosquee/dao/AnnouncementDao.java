package com.mosquee.dao;

import com.mosquee.model.Announcement;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la table announcement (annonces temporaires de la mosquee).
 */
public class AnnouncementDao {

    private final DatabaseManager databaseManager;

    public AnnouncementDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<Announcement> findAll() {
        String sql = """
                SELECT id, title, body, start_date, end_date, priority, active, created_at
                FROM announcement
                ORDER BY priority ASC, start_date DESC, id DESC
                """;
        List<Announcement> list = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des annonces.", e);
        }
    }

    public List<Announcement> findActiveForDate(LocalDate date) {
        String sql = """
                SELECT id, title, body, start_date, end_date, priority, active, created_at
                FROM announcement
                WHERE active = 1 AND start_date <= ? AND end_date >= ?
                ORDER BY priority ASC, id ASC
                """;
        List<Announcement> list = new ArrayList<>();
        String isoDate = date.toString();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isoDate);
            ps.setString(2, isoDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des annonces actives.", e);
        }
    }

    public long insert(Announcement announcement) {
        String sql = """
                INSERT INTO announcement (title, body, start_date, end_date, priority, active, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, announcement.title());
            ps.setString(2, announcement.body());
            ps.setString(3, announcement.startDate().toString());
            ps.setString(4, announcement.endDate().toString());
            ps.setInt(5, announcement.priority());
            ps.setInt(6, announcement.active() ? 1 : 0);
            ps.setString(7, announcement.createdAt() != null ? announcement.createdAt() : Instant.now().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : -1L;
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la creation de l'annonce.", e);
        }
    }

    public void update(Announcement announcement) {
        String sql = """
                UPDATE announcement
                SET title = ?, body = ?, start_date = ?, end_date = ?, priority = ?, active = ?
                WHERE id = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, announcement.title());
            ps.setString(2, announcement.body());
            ps.setString(3, announcement.startDate().toString());
            ps.setString(4, announcement.endDate().toString());
            ps.setInt(5, announcement.priority());
            ps.setInt(6, announcement.active() ? 1 : 0);
            ps.setLong(7, announcement.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la modification de l'annonce id=" + announcement.id(), e);
        }
    }

    public void deleteById(long id) {
        String sql = "DELETE FROM announcement WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la suppression de l'annonce id=" + id, e);
        }
    }

    public void deleteAll() {
        try (Connection conn = databaseManager.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM announcement");
        } catch (SQLException e) {
            throw new DaoException("Erreur lors du nettoyage de la table announcement.", e);
        }
    }

    private Announcement mapRow(ResultSet rs) throws SQLException {
        return new Announcement(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("body"),
                LocalDate.parse(rs.getString("start_date")),
                LocalDate.parse(rs.getString("end_date")),
                rs.getInt("priority"),
                rs.getInt("active") == 1,
                rs.getString("created_at")
        );
    }
}
