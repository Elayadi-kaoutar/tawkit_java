package com.mosquee.dao;

import com.mosquee.model.City;
import com.mosquee.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la table cities (villes mondiales + villes du Maroc, recherche et import en lot).
 */
public class CityDao {

    private final DatabaseManager databaseManager;

    public CityDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<City> findByCountry(String countryCode) {
        String sql = """
                SELECT id, country_code, name_ar, name_fr, name_en, name_tifinagh,
                       latitude, longitude, altitude, timezone, population
                FROM cities
                WHERE country_code = ?
                ORDER BY population DESC, name_fr ASC
                """;
        List<City> list = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, countryCode.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la lecture des villes du pays : " + countryCode, e);
        }
    }

    /**
     * Recherche par nom (FR, EN, AR, Tifinagh) ou nom de pays avec limite pour l'autocompletion.
     */
    public List<City> search(String query, String optionalCountryCode, int limit) {
        String clean = query == null ? "" : query.trim();
        String like = "%" + clean + "%";
        boolean hasCountry = optionalCountryCode != null && !optionalCountryCode.isBlank();

        String sql = """
                SELECT c.id, c.country_code, c.name_ar, c.name_fr, c.name_en, c.name_tifinagh,
                       c.latitude, c.longitude, c.altitude, c.timezone, c.population
                FROM cities c
                LEFT JOIN countries co ON co.code = c.country_code
                WHERE (? = '' OR c.name_fr LIKE ? OR c.name_en LIKE ? OR c.name_ar LIKE ?
                       OR COALESCE(c.name_tifinagh, '') LIKE ?
                       OR COALESCE(co.name_fr, '') LIKE ? OR COALESCE(co.name_en, '') LIKE ? OR COALESCE(co.name_ar, '') LIKE ?)
                """ + (hasCountry ? " AND c.country_code = ? " : "") + """
                ORDER BY c.population DESC, c.name_fr ASC
                LIMIT ?
                """;

        List<City> result = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setString(idx++, clean);
            ps.setString(idx++, like);
            ps.setString(idx++, like);
            ps.setString(idx++, like);
            ps.setString(idx++, like);
            ps.setString(idx++, like);
            ps.setString(idx++, like);
            ps.setString(idx++, like);
            if (hasCountry) {
                ps.setString(idx++, optionalCountryCode.trim().toUpperCase());
            }
            ps.setInt(idx, Math.max(1, Math.min(200, limit)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de la recherche de villes.", e);
        }
    }

    /**
     * Insere un lot de villes dans une transaction (ignore les doublons).
     */
    public int insertBatch(List<City> cities) {
        if (cities == null || cities.isEmpty()) {
            return 0;
        }
        String sql = """
                INSERT OR IGNORE INTO cities (
                    country_code, name_ar, name_fr, name_en, name_tifinagh,
                    latitude, longitude, altitude, timezone, population
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        int inserted = 0;
        try (Connection conn = databaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (City c : cities) {
                    ps.setString(1, c.countryCode());
                    ps.setString(2, c.nameAr());
                    ps.setString(3, c.nameFr());
                    ps.setString(4, c.nameEn());
                    ps.setString(5, c.nameTifinagh());
                    ps.setDouble(6, c.latitude());
                    ps.setDouble(7, c.longitude());
                    ps.setDouble(8, c.altitude());
                    ps.setString(9, c.timezone());
                    ps.setLong(10, c.population());
                    ps.addBatch();
                }
                int[] counts = ps.executeBatch();
                for (int cnt : counts) {
                    if (cnt > 0) {
                        inserted += cnt;
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
            return inserted;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors de l'import en lot des villes.", e);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM cities";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DaoException("Erreur lors du comptage des villes.", e);
        }
    }

    private City mapRow(ResultSet rs) throws SQLException {
        return new City(
                rs.getLong("id"),
                rs.getString("country_code"),
                rs.getString("name_ar"),
                rs.getString("name_fr"),
                rs.getString("name_en"),
                rs.getString("name_tifinagh"),
                rs.getDouble("latitude"),
                rs.getDouble("longitude"),
                rs.getDouble("altitude"),
                rs.getString("timezone"),
                rs.getLong("population")
        );
    }
}
