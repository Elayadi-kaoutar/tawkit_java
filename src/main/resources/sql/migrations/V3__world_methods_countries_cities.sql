-- Migration V3 : methodes de calcul parametrees, pays, villes mondiales et horaires fixes annuels.

CREATE TABLE IF NOT EXISTS calculation_method (
    code TEXT PRIMARY KEY,
    display_name TEXT NOT NULL,
    fajr_angle REAL NOT NULL,
    isha_angle REAL NOT NULL,
    isha_fixed_minutes INTEGER,
    maghrib_angle REAL NOT NULL DEFAULT 0.833,
    dhuhr_offset_min INTEGER NOT NULL DEFAULT 0,
    maghrib_offset_min INTEGER NOT NULL DEFAULT 0,
    default_asr_method TEXT NOT NULL DEFAULT 'STANDARD' CHECK (default_asr_method IN ('STANDARD', 'HANAFI')),
    high_latitude_rule TEXT NOT NULL DEFAULT 'NONE' CHECK (high_latitude_rule IN ('NONE', 'MIDNIGHT', 'ONE_SEVENTH', 'ANGLE_BASED'))
);

CREATE TABLE IF NOT EXISTS countries (
    code TEXT PRIMARY KEY,
    name_ar TEXT NOT NULL,
    name_fr TEXT NOT NULL,
    name_en TEXT NOT NULL,
    default_method_code TEXT NOT NULL,
    default_timezone TEXT NOT NULL,
    FOREIGN KEY (default_method_code) REFERENCES calculation_method (code)
);

CREATE TABLE IF NOT EXISTS cities (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    country_code TEXT NOT NULL,
    name_ar TEXT NOT NULL,
    name_fr TEXT NOT NULL,
    name_en TEXT NOT NULL,
    name_tifinagh TEXT,
    latitude REAL NOT NULL,
    longitude REAL NOT NULL,
    altitude REAL NOT NULL DEFAULT 0,
    timezone TEXT NOT NULL,
    population INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (country_code) REFERENCES countries (code),
    UNIQUE (country_code, name_en, latitude, longitude)
);

CREATE INDEX IF NOT EXISTS idx_cities_country ON cities (country_code);
CREATE INDEX IF NOT EXISTS idx_cities_name_fr ON cities (name_fr);
CREATE INDEX IF NOT EXISTS idx_cities_name_en ON cities (name_en);
CREATE INDEX IF NOT EXISTS idx_cities_name_ar ON cities (name_ar);

CREATE TABLE IF NOT EXISTS fixed_prayer_schedule (
    schedule_date TEXT PRIMARY KEY,
    fajr TEXT NOT NULL,
    chourouq TEXT NOT NULL,
    dhuhr TEXT NOT NULL,
    asr TEXT NOT NULL,
    maghrib TEXT NOT NULL,
    isha TEXT NOT NULL,
    source_label TEXT
);

-- Methodes de calcul officielles stockees en base (plus aucune constante metier figee dans Java).
INSERT OR IGNORE INTO calculation_method (
    code, display_name, fajr_angle, isha_angle, isha_fixed_minutes, maghrib_angle, dhuhr_offset_min, maghrib_offset_min, default_asr_method, high_latitude_rule
) VALUES
    ('MOROCCO', 'Maroc - Ministere des Habous (19° / 17°, +5 min Dhuhr/Maghrib)', 19.0, 17.0, NULL, 0.833, 5, 5, 'STANDARD', 'NONE'),
    ('MWL', 'Muslim World League (18° / 17°)', 18.0, 17.0, NULL, 0.833, 0, 0, 'STANDARD', 'NONE'),
    ('ISNA', 'ISNA Amerique du Nord (15° / 15°)', 15.0, 15.0, NULL, 0.833, 0, 0, 'STANDARD', 'ANGLE_BASED'),
    ('EGYPT', 'Autorite Egyptienne (19.5° / 17.5°)', 19.5, 17.5, NULL, 0.833, 0, 0, 'STANDARD', 'NONE'),
    ('UMM_AL_QURA', 'Umm al-Qura La Mecque (18.5° / +90 min)', 18.5, 0.0, 90, 0.833, 0, 0, 'STANDARD', 'NONE'),
    ('KARACHI', 'Universite de Karachi (18° / 18°)', 18.0, 18.0, NULL, 0.833, 0, 0, 'HANAFI', 'NONE'),
    ('TEHRAN', 'Universite de Teheran (17.7° / 14°, Maghrib 4.5°)', 17.7, 14.0, NULL, 4.5, 0, 0, 'STANDARD', 'NONE'),
    ('JAFARI', 'Jafari (16° / 14°, Maghrib 4°)', 16.0, 14.0, NULL, 4.0, 0, 0, 'STANDARD', 'NONE'),
    ('DIYANET', 'Diyanet Turquie (18° / 17°)', 18.0, 17.0, NULL, 0.833, 0, 0, 'STANDARD', 'ANGLE_BASED'),
    ('JAKIM', 'JAKIM Malaisie (20° / 18°)', 20.0, 18.0, NULL, 0.833, 0, 0, 'STANDARD', 'NONE'),
    ('KEMENAG', 'Kemenag Indonesie (20° / 18°)', 20.0, 18.0, NULL, 0.833, 0, 0, 'STANDARD', 'NONE'),
    ('UOIF', 'UOIF France (12° / 12°)', 12.0, 12.0, NULL, 0.833, 0, 0, 'STANDARD', 'ANGLE_BASED'),
    ('SINGAPORE', 'MUIS Singapour (20° / 18°)', 20.0, 18.0, NULL, 0.833, 0, 0, 'STANDARD', 'NONE'),
    ('MIDDLE_EAST', 'Moyen-Orient (18.5° / 17.5°)', 18.5, 17.5, NULL, 0.833, 0, 0, 'STANDARD', 'NONE'),
    ('CUSTOM', 'Methode personnalisee (angles libres)', 19.0, 17.0, NULL, 0.833, 0, 0, 'STANDARD', 'NONE');
