package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.dao.CalculationMethodDao;
import com.mosquee.dao.CityDao;
import com.mosquee.dao.CountryDao;
import com.mosquee.dao.FixedPrayerScheduleDao;
import com.mosquee.model.CalculationMethodRule;
import com.mosquee.model.City;
import com.mosquee.model.Country;
import com.mosquee.model.FixedScheduleEntry;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocationAndFixedScheduleTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldSeedMoroccoCitiesAndSupportAutocompleteAndGeoNamesImport() throws IOException {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("world.db").toString());
        new DatabaseInitializer(manager).initialize();

        CountryDao countryDao = new CountryDao(manager);
        CityDao cityDao = new CityDao(manager);
        CalculationMethodDao methodDao = new CalculationMethodDao(manager);
        AuditService auditService = new AuditService(new AuditLogDao(manager));
        LocationService locationService = new LocationService(countryDao, cityDao, methodDao, auditService);

        // Verification des methodes stockees en base (Maroc + monde).
        List<CalculationMethodRule> methods = locationService.findAllMethods();
        assertTrue(methods.size() >= 15);
        CalculationMethodRule morocco = locationService.findMethodByCode("MOROCCO").orElseThrow();
        assertEquals(19.0, morocco.fajrAngle());
        assertEquals(17.0, morocco.ishaAngle());
        assertEquals(5, morocco.dhuhrOffsetMin());
        assertEquals(5, morocco.maghribOffsetMin());

        // Verification du Maroc : plus de 50 villes avec noms AR, FR, EN, Tifinagh et fuseaux.
        List<City> moroccoCities = locationService.findCitiesByCountry("MA");
        assertTrue(moroccoCities.size() >= 50);
        assertTrue(moroccoCities.stream().anyMatch(c -> c.nameFr().equals("Laâyoune") && c.timezone().equals("Africa/El_Aaiun")));
        assertTrue(moroccoCities.stream().anyMatch(c -> c.nameFr().equals("Casablanca") && "ⴰⵏⴼⴰ".equals(c.nameTifinagh())));

        // Autocompletion par nom arabe, francais ou Tifinagh.
        assertFalse(locationService.searchCities("الدار البيضاء", null, 10).isEmpty());
        assertFalse(locationService.searchCities("Chefchaouen", "MA", 10).isEmpty());
        assertFalse(locationService.searchCities("ⴰⴳⴰⴷⵉⵔ", null, 10).isEmpty());

        // Import au format CSV + GeoNames (tabulations).
        String csvSample = """
                country_code,name_en,name_fr,name_ar,latitude,longitude,altitude,timezone,population
                BE,Brussels,Bruxelles,بروكسل,50.8503,4.3517,20,Europe/Brussels,1200000
                """;
        int csvImported = locationService.importCities(
                new ByteArrayInputStream(csvSample.getBytes(StandardCharsets.UTF_8)), "admin");
        assertEquals(1, csvImported);
        assertFalse(locationService.searchCities("Bruxelles", "BE", 5).isEmpty());

        String geoNamesLine = "2988507\tLyon-Test\tLyon-Test\t\t45.75\t4.85\tP\tPPLA\tFR\t\t\t\t\t\t500000\t170\t\tEurope/Paris\t2024-01-01\n";
        int geoImported = locationService.importCities(
                new ByteArrayInputStream(geoNamesLine.getBytes(StandardCharsets.UTF_8)), "admin");
        assertEquals(1, geoImported);
        Country fr = locationService.findCountry("FR").orElseThrow();
        assertEquals("UOIF", fr.defaultMethodCode());
    }

    @Test
    void shouldImportAndRetrieveAnnualFixedPrayerSchedules() throws IOException {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("fixed.db").toString());
        new DatabaseInitializer(manager).initialize();

        FixedPrayerScheduleDao dao = new FixedPrayerScheduleDao(manager);
        FixedScheduleService service = new FixedScheduleService(dao, new AuditService(new AuditLogDao(manager)));

        String csv = """
                date,fajr,chourouq,dhuhr,asr,maghrib,isha
                2026-05-15,04:36,06:18,13:21,17:01,20:19,21:45
                2026-05-16,04:35,06:17,13:21,17:01,20:20,21:46
                """;
        int count = service.importFromCsv(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)), "Habous Fes", "admin");
        assertEquals(2, count);

        FixedScheduleEntry entry = service.findForDate(LocalDate.of(2026, 5, 15)).orElseThrow();
        assertEquals(LocalTime.of(4, 36), entry.fajr());
        assertEquals(LocalTime.of(13, 21), entry.dhuhr());
        assertEquals(LocalTime.of(20, 19), entry.maghrib());
    }
}
