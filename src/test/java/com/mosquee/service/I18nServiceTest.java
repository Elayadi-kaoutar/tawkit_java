package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.LanguageDao;
import com.mosquee.model.LanguageInfo;
import com.mosquee.model.NumeralStyle;
import com.mosquee.model.PrayerName;
import com.mosquee.util.DatabaseManager;
import com.mosquee.util.TimeFormatUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.ComponentOrientation;
import java.awt.Font;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class I18nServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoad45LanguagesSupportRtlAndFallbackToEnglishThenArabic() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("i18n.db").toString());
        new DatabaseInitializer(manager).initialize();

        LanguageDao languageDao = new LanguageDao(manager);
        List<LanguageInfo> languages = languageDao.findAllEnabled();
        assertEquals(45, languages.size());

        I18nService i18n = new I18nService(languageDao);

        // Par defaut : arabe RTL.
        assertEquals("ar", i18n.getCurrentLanguageCode());
        assertTrue(i18n.isRtl());
        assertEquals(ComponentOrientation.RIGHT_TO_LEFT, i18n.getComponentOrientation());
        assertEquals("الفجر", i18n.prayerName(PrayerName.FAJR));

        // Verification des autres langues RTL demandees.
        for (String rtlCode : List.of("fa", "ur", "ps", "ku", "ug")) {
            i18n.setLanguage(rtlCode);
            assertTrue(i18n.isRtl(), rtlCode + " doit etre RTL");
        }

        // Verification langue LTR + repli automatique vers EN puis AR.
        i18n.setLanguage("az");
        assertFalse(i18n.isRtl());
        assertEquals("Sübh", i18n.prayerName(PrayerName.FAJR));
        assertEquals("Save & Apply", i18n.t("admin.save"));

        // Surcharge personnalisee en base SQLite prioritaire sur le fichier .properties.
        languageDao.upsertTranslation("fr", "prayer.FAJR", "Fajr (Mosquee)");
        i18n.setLanguage("fr");
        i18n.reload();
        assertEquals("Fajr (Mosquee)", i18n.prayerName(PrayerName.FAJR));
    }

    @Test
    void shouldFormatNumeralsFontsAndLocalizedDates() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("i18n-numerals.db").toString());
        new DatabaseInitializer(manager).initialize();

        I18nService i18n = new I18nService(new LanguageDao(manager));
        i18n.setLanguage("fr");
        i18n.setNumeralStyle(NumeralStyle.WESTERN);
        assertEquals("05:42", TimeFormatUtil.formatTimeHm(LocalTime.of(5, 42), false, i18n));

        i18n.setNumeralStyle(NumeralStyle.ARABIC_INDIC);
        assertEquals("٠٥:٤٢", TimeFormatUtil.formatTimeHm(LocalTime.of(5, 42), false, i18n));

        i18n.setNumeralStyle(NumeralStyle.PERSIAN);
        assertEquals("۰۵:۴۲", TimeFormatUtil.formatTimeHm(LocalTime.of(5, 42), false, i18n));

        // Formatage dates localisees
        i18n.setLanguage("en");
        i18n.setNumeralStyle(NumeralStyle.WESTERN);
        String greg = TimeFormatUtil.formatGregorianDate(LocalDate.of(2026, 5, 15), i18n);
        assertTrue(greg.contains("Friday") && greg.contains("May"));

        HijriService hijriService = new HijriService();
        String hijri = hijriService.formatLocalized(LocalDate.of(2026, 5, 15), 0, i18n);
        assertFalse(hijri.isBlank());

        // Resolution de polices sur differents scripts
        for (String lang : List.of("ar", "hi", "ta", "th", "zh", "ja", "am")) {
            i18n.setLanguage(lang);
            Font f = i18n.resolveDefaultFont(Font.BOLD, 20);
            assertNotNull(f);
        }
    }
}
