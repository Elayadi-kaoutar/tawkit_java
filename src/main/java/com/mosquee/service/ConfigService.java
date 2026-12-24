package com.mosquee.service;

import com.mosquee.dao.SettingDao;
import com.mosquee.model.AsrMethod;
import com.mosquee.model.CalculationMethod;
import com.mosquee.model.HighLatitudeRule;
import com.mosquee.model.HijriCalendarMode;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.NumeralStyle;
import com.mosquee.model.PrayerName;
import com.mosquee.model.ScreenOrientation;
import com.mosquee.model.ThemeType;

import java.time.ZoneId;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Charge, valide et enregistre les parametres de la mosquee depuis la table
 * setting.
 */
public class ConfigService {

    private final SettingDao settingDao;
    private final AuditService auditService;

    public ConfigService(SettingDao settingDao, AuditService auditService) {
        this.settingDao = settingDao;
        this.auditService = auditService;
    }

    /**
     * Reconstruit l'objet type MosqueConfig a partir des paires cle/valeur en base.
     */
    public MosqueConfig loadConfig() {
        Map<String, String> raw = settingDao.findAllAsMap();

        Map<PrayerName, Integer> offsets = new EnumMap<>(PrayerName.class);
        for (PrayerName p : new PrayerName[] {
                PrayerName.FAJR, PrayerName.CHOUROUQ, PrayerName.DHUHR,
                PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA }) {
            offsets.put(p, parseInt(raw, "prayer.offset." + p.name(), 0));
        }

        return new MosqueConfig(
                raw.getOrDefault("mosque.name", "Mosquee"),
                raw.getOrDefault("mosque.city", ""),
                parseDouble(raw, "mosque.latitude", 34.0331),
                parseDouble(raw, "mosque.longitude", -5.0003),
                ZoneId.of(raw.getOrDefault("mosque.timezone", "Africa/Casablanca")),
                CalculationMethod.valueOf(raw.getOrDefault("prayer.method", CalculationMethod.CUSTOM.name())),
                parseDouble(raw, "prayer.custom_fajr_angle", 19.0),
                parseDouble(raw, "prayer.custom_isha_angle", 17.0),
                AsrMethod.valueOf(raw.getOrDefault("prayer.asr_method", AsrMethod.STANDARD.name())),
                offsets,
                parseInt(raw, "hijri.adjustment_days", 0),
                parseInt(raw, "scheduler.pre_adhan_minutes", 5),
                parseInt(raw, "scheduler.adhan_duration_seconds", 180),
                parseInt(raw, "scheduler.prayer_dim_minutes", 10),
                raw.getOrDefault("audio.adhan_file", "default.wav"),
                parseInt(raw, "audio.volume", 80),
                Boolean.parseBoolean(raw.getOrDefault("audio.pre_adhan_beep", "true")),
                Boolean.parseBoolean(raw.getOrDefault("audio.iqama_beep", "true")),
                parseInt(raw, "audio.iqama_volume", 85),

                ScreenOrientation.valueOf(raw.getOrDefault("ui.orientation", ScreenOrientation.HORIZONTAL.name())),
                ThemeType.valueOf(raw.getOrDefault("ui.theme", ThemeType.DARK_EMERALD.name())),
                raw.getOrDefault("ui.background_image", ""),
                parseInt(raw, "content.rotation_seconds", 15),
                parseInt(raw, "config.schema_version", 1));
    }

    /**
     * Valide et sauvegarde une configuration complete, en enregistrant chaque champ
     * modifie dans l'audit.
     */
    public void saveConfig(MosqueConfig config, String actor) {
        validateConfig(config);

        Map<String, String> previous = settingDao.findAllAsMap();
        Map<String, String> updated = toMap(config);

        settingDao.upsertAll(updated);

        for (Map.Entry<String, String> entry : updated.entrySet()) {
            String oldVal = previous.get(entry.getKey());
            if (!Objects.equals(oldVal, entry.getValue())) {
                auditService.log(actor, "UPDATE_SETTING", "setting", entry.getKey(), oldVal, entry.getValue());
            }
        }
    }

    private void validateConfig(MosqueConfig config) {
        if (config.mosqueName() == null || config.mosqueName().isBlank()) {
            throw new IllegalArgumentException("Le nom de la mosquee est obligatoire.");
        }
        if (config.latitude() < -66.0 || config.latitude() > 66.0) {
            throw new IllegalArgumentException("La latitude doit etre comprise entre -66 et +66 degres.");
        }
        if (config.longitude() < -180.0 || config.longitude() > 180.0) {
            throw new IllegalArgumentException("La longitude doit etre comprise entre -180 et +180 degres.");
        }
        if (config.customFajrAngle() < 5.0 || config.customFajrAngle() > 25.0) {
            throw new IllegalArgumentException("L'angle Fajr doit etre compris entre 5 et 25 degres.");
        }
        if (config.customIshaAngle() < 5.0 || config.customIshaAngle() > 25.0) {
            throw new IllegalArgumentException("L'angle Isha doit etre compris entre 5 et 25 degres.");
        }
        if (config.hijriAdjustmentDays() < -1 || config.hijriAdjustmentDays() > 1) {
            throw new IllegalArgumentException("L'ajustement Hijri doit etre -1, 0 ou +1 jour.");
        }
        if (config.preAdhanMinutes() < 0 || config.preAdhanMinutes() > 60) {
            throw new IllegalArgumentException("Le delai avant adhan doit etre entre 0 et 60 minutes.");
        }
        
        if (config.adhanDurationSeconds() < 10 || config.adhanDurationSeconds() > 600) {
            throw new IllegalArgumentException("La duree de l'adhan doit etre entre 10 et 600 secondes.");
        }
        if (config.prayerDimMinutes() < 1 || config.prayerDimMinutes() > 60) {
            throw new IllegalArgumentException("La duree d'assombrissement doit etre entre 1 et 60 minutes.");
        }
        if (config.audioVolume() < 0 || config.audioVolume() > 100) {
            throw new IllegalArgumentException("Le volume audio doit etre entre 0 et 100.");
        }
        if (config.contentRotationSeconds() < 3 || config.contentRotationSeconds() > 300) {
            throw new IllegalArgumentException("La duree de rotation du bandeau doit etre entre 3 et 300 secondes.");
        }
        if (config.iqamaVolume() < 0 || config.iqamaVolume() > 100) {
            throw new IllegalArgumentException("Le volume de l'iqama doit etre entre 0 et 100.");
        }

    }

    private Map<String, String> toMap(MosqueConfig config) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("mosque.name", config.mosqueName().trim());
        map.put("mosque.city", config.city() == null ? "" : config.city().trim());
        map.put("mosque.latitude", Double.toString(config.latitude()));
        map.put("mosque.longitude", Double.toString(config.longitude()));
        map.put("mosque.timezone", config.zoneId().getId());
        map.put("prayer.method", config.calculationMethod().name());
        map.put("prayer.custom_fajr_angle", Double.toString(config.customFajrAngle()));
        map.put("prayer.custom_isha_angle", Double.toString(config.customIshaAngle()));
        map.put("prayer.asr_method", config.asrMethod().name());

        for (PrayerName p : new PrayerName[] {
                PrayerName.FAJR, PrayerName.CHOUROUQ, PrayerName.DHUHR,
                PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA }) {
            int offset = config.offsets() != null ? config.offsets().getOrDefault(p, 0) : 0;
            map.put("prayer.offset." + p.name(), Integer.toString(offset));
        }

        map.put("hijri.adjustment_days", Integer.toString(config.hijriAdjustmentDays()));
        map.put("scheduler.pre_adhan_minutes", Integer.toString(config.preAdhanMinutes()));
        map.put("scheduler.adhan_duration_seconds", Integer.toString(config.adhanDurationSeconds()));
        map.put("scheduler.prayer_dim_minutes", Integer.toString(config.prayerDimMinutes()));
        map.put("audio.adhan_file", config.adhanFile() == null ? "" : config.adhanFile().trim());
        map.put("audio.volume", Integer.toString(config.audioVolume()));
        map.put("audio.pre_adhan_beep", Boolean.toString(config.preAdhanBeep()));
        map.put("audio.iqama_beep", Boolean.toString(config.iqamaBeep()));
        map.put("audio.iqama_volume", Integer.toString(config.iqamaVolume()));
        map.put("ui.orientation", config.orientation().name());
        map.put("ui.theme", config.theme().name());
        map.put("ui.background_image", config.backgroundImage() == null ? "" : config.backgroundImage().trim());
        map.put("content.rotation_seconds", Integer.toString(config.contentRotationSeconds()));
        map.put("config.schema_version", Integer.toString(config.schemaVersion()));
        return map;
    }

    /**
     * Lit un parametre texte quelconque depuis la table setting.
     */
    public String getString(String key, String fallback) {
        return settingDao.findByKey(key).orElse(fallback);
    }

    public int getInt(String key, int fallback) {
        String val = settingDao.findByKey(key).orElse(null);
        if (val == null || val.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean getBoolean(String key, boolean fallback) {
        String val = settingDao.findByKey(key).orElse(null);
        return (val == null || val.isBlank()) ? fallback : Boolean.parseBoolean(val.trim());
    }

    /**
     * Enregistre plusieurs parametres cle/valeur en enregistrant l'audit pour
     * chaque changement.
     */
    public void saveSettings(Map<String, String> values, String actor) {
        Map<String, String> previous = settingDao.findAllAsMap();
        settingDao.upsertAll(values);
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String oldVal = previous.get(entry.getKey());
            if (!Objects.equals(oldVal, entry.getValue())) {
                auditService.log(actor, "UPDATE_SETTING", "setting", entry.getKey(), oldVal, entry.getValue());
            }
        }
    }

    public String getLanguage() {
        return getString("ui.language", "ar");
    }

    public NumeralStyle getNumeralStyle() {
        String raw = getString("ui.numeral_style", NumeralStyle.WESTERN.name());
        try {
            return NumeralStyle.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            return NumeralStyle.WESTERN;
        }
    }

    public boolean isFormat12h() {
        return "12H".equalsIgnoreCase(getString("ui.time_format", "24H"));
    }

    public int getFontScale() {
        int val = getInt("ui.font_scale", 100);
        return Math.max(70, Math.min(150, val));
    }

    public boolean isDarkMode() {
        return getBoolean("ui.dark_mode", true);
    }

    public boolean isShowHijri() {
        return getBoolean("ui.show_hijri", true);
    }

    public boolean isShowGregorian() {
        return getBoolean("ui.show_gregorian", true);
    }

    public HighLatitudeRule getHighLatitudeRule() {
        try {
            return HighLatitudeRule.valueOf(getString("prayer.high_latitude_rule", "NONE").trim());
        } catch (IllegalArgumentException e) {
            return HighLatitudeRule.NONE;
        }
    }

    public boolean isUseFixedSchedule() {
        return getBoolean("prayer.use_fixed_schedule", false);
    }

    public boolean isRamadanMode() {
        return getBoolean("prayer.ramadan_mode", false);
    }

    public int getRamadanIshaPlusMin() {
        return getInt("prayer.ramadan_isha_plus_min", 90);
    }

    public int getRamadanImsakMin() {
        return getInt("prayer.ramadan_imsak_min", 10);
    }

    public String getRamadanTarawihTime() {
        return getString("prayer.ramadan_tarawih_time", "21:30");
    }

    public String getJumuahKhotbaTime() {
        return getString("prayer.jumuah_khotba_time", "13:15");
    }

    public int getJumuahReminderMin() {
        return getInt("prayer.jumuah_reminder_min", 15);
    }

    public boolean isIqamaRound5() {
        return getBoolean("prayer.iqama_round_5", false);
    }

    public HijriCalendarMode getHijriCalendarMode() {
        try {
            return HijriCalendarMode.valueOf(getString("ui.hijri_calendar_mode", "MOROCCO_OFFICIAL").trim());
        } catch (IllegalArgumentException e) {
            return HijriCalendarMode.MOROCCO_OFFICIAL;
        }
    }

    private double parseDouble(Map<String, String> raw, String key, double fallback) {
        String val = raw.get(key);
        if (val == null || val.isBlank()) {
            return fallback;
        }
        return Double.parseDouble(val.trim());
    }

    private int parseInt(Map<String, String> raw, String key, int fallback) {
        String val = raw.get(key);
        if (val == null || val.isBlank()) {
            return fallback;
        }
        return Integer.parseInt(val.trim());
    }
    public String getSetting(String key, String defaultValue) {
        return settingDao.findAllAsMap().getOrDefault(key, defaultValue);
    }
}
