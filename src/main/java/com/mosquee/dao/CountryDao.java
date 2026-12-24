package com.mosquee.dao;

import com.mosquee.model.Country;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO de la table countries (pays et methode de calcul par defaut).
 */
public class CountryDao {

    private final DatabaseManager databaseManager;

    public CountryDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<Country> findAll() {
        String sql = """
                SELECT code, name_ar, name_fr, name_en, default_method_code, default_timezone
                FROM countries
                ORDER BY CASE WHEN code = 'MA' THEN 0 ELSE 1 END, name_fr
                """;
        List<Country> list = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des pays.", e);
        }
    }

    public Optional<Country> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String sql = """
                SELECT code, name_ar, name_fr, name_en, default_method_code, default_timezone
                FROM countries
                WHERE code = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture du pays : " + code, e);
        }
    }

    public void insertIfAbsent(Country country) {
        String sql = """
                INSERT OR IGNORE INTO countries (code, name_ar, name_fr, name_en, default_method_code, default_timezone)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, country.code().trim().toUpperCase());
            ps.setString(2, country.nameAr());
            ps.setString(3, country.nameFr());
            ps.setString(4, country.nameEn());
            ps.setString(5, country.defaultMethodCode());
            ps.setString(6, country.defaultTimezone());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de l'insertion du pays : " + country.code(), e);
        }
    }

    private Country mapRow(ResultSet rs) throws SQLException {
        return new Country(
                rs.getString("code"),
                rs.getString("name_ar"),
                rs.getString("name_fr"),
                rs.getString("name_en"),
                rs.getString("default_method_code"),
                rs.getString("default_timezone")
        );
    }
}
