package com.mosquee.dao;

import com.mosquee.model.LanguageInfo;
import com.mosquee.model.NumeralStyle;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DAO des tables languages et translations (gestion du multilingue en SQLite).
 */
public class LanguageDao {

    private final DatabaseManager databaseManager;

    public LanguageDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Retourne toutes les langues activees en base.
     */
    public List<LanguageInfo> findAllEnabled() {
        String sql = "SELECT code, native_name, rtl, preferred_font, default_numerals, enabled FROM languages WHERE enabled = 1 ORDER BY rowid";
        List<LanguageInfo> list = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapLanguage(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des langues.", e);
        }
    }

    /**
     * Recherche une langue par son code ISO (insensible a la casse).
     */
    public Optional<LanguageInfo> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT code, native_name, rtl, preferred_font, default_numerals, enabled FROM languages WHERE code = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapLanguage(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture de la langue : " + code, e);
        }
    }

    /**
     * Met a jour la police preferee d'une langue dans la base.
     */
    public void updatePreferredFont(String code, String fontName) {
        String sql = "UPDATE languages SET preferred_font = ? WHERE code = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fontName);
            ps.setString(2, code.trim().toLowerCase());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la mise a jour de la police pour : " + code, e);
        }
    }

    /**
     * Lit les traductions personnalisees stockees dans la table translations pour une langue.
     */
    public Map<String, String> findTranslations(String langCode) {
        String sql = "SELECT msg_key, msg_value FROM translations WHERE lang_code = ?";
        Map<String, String> map = new LinkedHashMap<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, langCode.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("msg_key"), rs.getString("msg_value"));
                }
            }
            return map;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des traductions pour : " + langCode, e);
        }
    }

    /**
     * Ajoute ou met a jour une traduction personnalisee en base.
     */
    public void upsertTranslation(String langCode, String key, String value) {
        String sql = """
                INSERT INTO translations (lang_code, msg_key, msg_value)
                VALUES (?, ?, ?)
                ON CONFLICT(lang_code, msg_key) DO UPDATE SET msg_value = excluded.msg_value
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, langCode.trim().toLowerCase());
            ps.setString(2, key);
            ps.setString(3, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de l'enregistrement de la traduction : " + key, e);
        }
    }

    private LanguageInfo mapLanguage(ResultSet rs) throws SQLException {
        String numeralsRaw = rs.getString("default_numerals");
        NumeralStyle numerals = NumeralStyle.WESTERN;
        if (numeralsRaw != null && !numeralsRaw.isBlank()) {
            try {
                numerals = NumeralStyle.valueOf(numeralsRaw.trim());
            } catch (IllegalArgumentException ignored) {
                numerals = NumeralStyle.WESTERN;
            }
        }
        return new LanguageInfo(
                rs.getString("code"),
                rs.getString("native_name"),
                rs.getInt("rtl") == 1,
                rs.getString("preferred_font"),
                numerals,
                rs.getInt("enabled") == 1
        );
    }
}
