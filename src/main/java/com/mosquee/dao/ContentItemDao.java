package com.mosquee.dao;

import com.mosquee.model.ContentCategory;
import com.mosquee.model.ContentItem;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la table content_item (versets, invocations, adhkar, hadiths et rappels).
 */
public class ContentItemDao {

    private final DatabaseManager databaseManager;

    public ContentItemDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<ContentItem> findAll() {
        String sql = """
                SELECT id, category, arabic_text, translation_fr, source_ref, active, display_order, created_at
                FROM content_item
                ORDER BY display_order ASC, id ASC
                """;
        return queryList(sql);
    }

    public List<ContentItem> findActive() {
        String sql = """
                SELECT id, category, arabic_text, translation_fr, source_ref, active, display_order, created_at
                FROM content_item
                WHERE active = 1
                ORDER BY display_order ASC, id ASC
                """;
        return queryList(sql);
    }

    public long insert(ContentItem item) {
        String sql = """
                INSERT INTO content_item (category, arabic_text, translation_fr, source_ref, active, display_order, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, item.category().name());
            ps.setString(2, item.arabicText());
            ps.setString(3, item.translationFr());
            ps.setString(4, item.sourceRef());
            ps.setInt(5, item.active() ? 1 : 0);
            ps.setInt(6, item.displayOrder());
            ps.setString(7, item.createdAt() != null ? item.createdAt() : Instant.now().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : -1L;
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de l'ajout d'un element de contenu.", e);
        }
    }

    public void update(ContentItem item) {
        String sql = """
                UPDATE content_item
                SET category = ?, arabic_text = ?, translation_fr = ?, source_ref = ?, active = ?, display_order = ?
                WHERE id = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.category().name());
            ps.setString(2, item.arabicText());
            ps.setString(3, item.translationFr());
            ps.setString(4, item.sourceRef());
            ps.setInt(5, item.active() ? 1 : 0);
            ps.setInt(6, item.displayOrder());
            ps.setLong(7, item.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la modification du contenu id=" + item.id(), e);
        }
    }

    public void deleteById(long id) {
        String sql = "DELETE FROM content_item WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la suppression du contenu id=" + id, e);
        }
    }

    public void deleteAll() {
        try (Connection conn = databaseManager.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM content_item");
        } catch (SQLException e) {
            throw new DaoException("Erreur lors du nettoyage de la table content_item.", e);
        }
    }

    private List<ContentItem> queryList(String sql) {
        List<ContentItem> items = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new ContentItem(
                        rs.getLong("id"),
                        ContentCategory.valueOf(rs.getString("category")),
                        rs.getString("arabic_text"),
                        rs.getString("translation_fr"),
                        rs.getString("source_ref"),
                        rs.getInt("active") == 1,
                        rs.getInt("display_order"),
                        rs.getString("created_at")
                ));
            }
            return items;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des contenus.", e);
        }
    }
}
