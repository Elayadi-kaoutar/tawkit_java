package com.mosquee.service;

import com.mosquee.dao.CalculationMethodDao;
import com.mosquee.dao.CityDao;
import com.mosquee.dao.CountryDao;
import com.mosquee.model.CalculationMethodRule;
import com.mosquee.model.City;
import com.mosquee.model.Country;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Gere les pays, la recherche de villes avec autocompletion, les methodes de calcul en base
 * et l'import de fichiers mondiaux (GeoNames cities15000.txt ou CSV).
 */
public class LocationService {

    private final CountryDao countryDao;
    private final CityDao cityDao;
    private final CalculationMethodDao methodDao;
    private final AuditService auditService;

    public LocationService(
            CountryDao countryDao,
            CityDao cityDao,
            CalculationMethodDao methodDao,
            AuditService auditService
    ) {
        this.countryDao = countryDao;
        this.cityDao = cityDao;
        this.methodDao = methodDao;
        this.auditService = auditService;
    }

    public List<Country> findAllCountries() {
        return countryDao.findAll();
    }

    public Optional<Country> findCountry(String code) {
        return countryDao.findByCode(code);
    }

    public List<City> findCitiesByCountry(String countryCode) {
        return cityDao.findByCountry(countryCode);
    }

    public List<City> searchCities(String query, String optionalCountryCode, int limit) {
        return cityDao.search(query, optionalCountryCode, limit);
    }

    public List<CalculationMethodRule> findAllMethods() {
        return methodDao.findAll();
    }

    public Optional<CalculationMethodRule> findMethodByCode(String code) {
        return methodDao.findByCode(code);
    }

    public void saveCustomMethod(CalculationMethodRule rule, String actor) {
        methodDao.upsert(rule);
        auditService.log(actor, "SAVE_CALCULATION_METHOD", "calculation_method", rule.code(), null, rule.displayName());
    }

    /**
     * Importe une base de villes depuis un fichier GeoNames (.txt separe par tabulations)
     * ou un fichier CSV simple : country_code,name_en,name_fr,name_ar,lat,lon,alt,timezone,population.
     */
    public int importCities(InputStream inputStream, String actor) throws IOException {
        List<City> batch = new ArrayList<>();
        Set<String> seenCountries = new HashSet<>();
        for (Country c : countryDao.findAll()) {
            seenCountries.add(c.code());
        }

        int totalImported = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                City city = parseLine(trimmed);
                if (city == null) {
                    continue;
                }
                if (!seenCountries.contains(city.countryCode())) {
                    countryDao.insertIfAbsent(new Country(
                            city.countryCode(),
                            city.countryCode(),
                            city.countryCode(),
                            city.countryCode(),
                            "MWL",
                            city.timezone()
                    ));
                    seenCountries.add(city.countryCode());
                }
                batch.add(city);
                if (batch.size() >= 500) {
                    totalImported += cityDao.insertBatch(batch);
                    batch.clear();
                }
            }
        }
        if (!batch.isEmpty()) {
            totalImported += cityDao.insertBatch(batch);
        }
        if (totalImported > 0) {
            auditService.log(actor, "IMPORT_CITIES", "cities", null, null, totalImported + " villes importees");
        }
        return totalImported;
    }

    private City parseLine(String line) {
        if (line.contains("\t")) {
            return parseGeoNamesLine(line);
        }
        return parseCsvLine(line);
    }

    /**
     * Format officiel GeoNames (cities15000.txt / cities5000.txt) :
     * 0:geonameid, 1:name, 2:asciiname, 3:alternatenames, 4:lat, 5:lon, 6:class, 7:code,
     * 8:country, ..., 14:population, 15:elevation, 16:dem, 17:timezone, 18:moddate.
     */
    private City parseGeoNamesLine(String line) {
        String[] cols = line.split("\t", -1);
        if (cols.length < 18) {
            return null;
        }
        try {
            String nameEn = cols[1].trim();
            String ascii = cols[2].trim();
            double lat = Double.parseDouble(cols[4].trim());
            double lon = Double.parseDouble(cols[5].trim());
            String country = cols[8].trim().toUpperCase();
            long pop = cols[14].isBlank() ? 0L : Long.parseLong(cols[14].trim());
            double alt = cols[15].isBlank() ? 0.0 : Double.parseDouble(cols[15].trim());
            String tz = cols[17].trim();
            if (country.isEmpty() || tz.isEmpty()) {
                return null;
            }
            ZoneId.of(tz);
            String display = ascii.isEmpty() ? nameEn : ascii;
            return new City(0L, country, nameEn, display, nameEn, null, lat, lon, alt, tz, pop);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Format CSV : country_code,name_en,name_fr,name_ar,latitude,longitude,altitude,timezone,population
     * (accepte virgule ou point-virgule ; ignore la ligne d'en-tete).
     */
    private City parseCsvLine(String line) {
        String sep = line.contains(";") ? ";" : ",";
        String[] cols = line.split(sep, -1);
        if (cols.length < 8) {
            return null;
        }
        if ("country_code".equalsIgnoreCase(cols[0].trim())) {
            return null;
        }
        try {
            String country = cols[0].trim().toUpperCase();
            String nameEn = cols[1].trim();
            String nameFr = cols[2].trim().isEmpty() ? nameEn : cols[2].trim();
            String nameAr = cols[3].trim().isEmpty() ? nameFr : cols[3].trim();
            double lat = Double.parseDouble(cols[4].trim().replace(',', '.'));
            double lon = Double.parseDouble(cols[5].trim().replace(',', '.'));
            double alt = cols[6].trim().isEmpty() ? 0.0 : Double.parseDouble(cols[6].trim().replace(',', '.'));
            String tz = cols[7].trim();
            long pop = (cols.length >= 9 && !cols[8].trim().isEmpty()) ? Long.parseLong(cols[8].trim()) : 0L;
            ZoneId.of(tz);
            return new City(0L, country, nameAr, nameFr, nameEn, null, lat, lon, alt, tz, pop);
        } catch (Exception e) {
            return null;
        }
    }
    private static final double SAME_NAME_KM = 100;
    private static final double NEAREST_CITY_KM = 30;

    /**
     * Retrouve le pays d'une mosquee a partir de sa position : une ville du meme nom a moins de
     * 100 km, sinon la ville connue la plus proche a moins de 30 km. Vide si aucune ne convient.
     */
    public Optional<Country> findCountryFor(String cityName, double latitude, double longitude) {
        Country sameName = null;
        Country nearest = null;
        double sameNameKm = SAME_NAME_KM;
        double nearestKm = NEAREST_CITY_KM;
        String wanted = cityName == null ? "" : cityName.trim();
        for (Country country : countryDao.findAll()) {
            for (City city : cityDao.findByCountry(country.code())) {
                double km = distanceKm(latitude, longitude, city.latitude(), city.longitude());
                if (km <= nearestKm) {
                    nearestKm = km;
                    nearest = country;
                }
                if (km <= sameNameKm && (wanted.equalsIgnoreCase(city.nameFr())
                        || wanted.equalsIgnoreCase(city.nameEn()) || wanted.equals(city.nameAr()))) {
                    sameNameKm = km;
                    sameName = country;
                }
            }
        }
        return Optional.ofNullable(sameName != null ? sameName : nearest);
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double x = Math.toRadians(lon2 - lon1) * Math.cos(Math.toRadians((lat1 + lat2) / 2));
        double y = Math.toRadians(lat2 - lat1);
        return 6371 * Math.hypot(x, y);
    }

}
