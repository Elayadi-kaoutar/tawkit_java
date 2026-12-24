-- Migration V5 : tables et colonnes des fonctionnalites Tawkit (profils, audio par evenement,
-- planification d'ecran, diaporama, meteo, raccourcis, annonces urgentes/recurrentes).

-- Extension sans perte de donnees des tables existantes announcement et content_item.
ALTER TABLE announcement ADD COLUMN is_urgent INTEGER NOT NULL DEFAULT 0;
ALTER TABLE announcement ADD COLUMN is_recurring INTEGER NOT NULL DEFAULT 0;
ALTER TABLE announcement ADD COLUMN recurrence_rule TEXT;
ALTER TABLE announcement ADD COLUMN lang_code TEXT;

ALTER TABLE content_item ADD COLUMN lang_code TEXT NOT NULL DEFAULT 'fr';
ALTER TABLE content_item ADD COLUMN time_slot TEXT NOT NULL DEFAULT 'ANY';

-- Profils d'affichage (Normal, Vendredi, Ramadan, Ete, etc.).
CREATE TABLE IF NOT EXISTS display_profile (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    is_active INTEGER NOT NULL DEFAULT 0 CHECK (is_active IN (0, 1)),
    auto_schedule_rule TEXT NOT NULL DEFAULT 'NONE' CHECK (auto_schedule_rule IN ('NONE', 'FRIDAY', 'RAMADAN', 'DATE_RANGE')),
    start_date TEXT,
    end_date TEXT,
    theme TEXT NOT NULL DEFAULT 'DARK_EMERALD',
    orientation TEXT NOT NULL DEFAULT 'HORIZONTAL',
    background_mode TEXT NOT NULL DEFAULT 'GRADIENT' CHECK (background_mode IN ('GRADIENT', 'SOLID', 'IMAGE', 'FOLDER', 'PER_PRAYER')),
    background_value TEXT,
    background_opacity INTEGER NOT NULL DEFAULT 75 CHECK (background_opacity >= 0 AND background_opacity <= 100),
    dark_mode INTEGER NOT NULL DEFAULT 1 CHECK (dark_mode IN (0, 1)),
    font_scale INTEGER NOT NULL DEFAULT 100 CHECK (font_scale >= 70 AND font_scale <= 150),
    ramadan_isha_offset_min INTEGER,
    tarawih_time TEXT,
    imsak_offset_min INTEGER NOT NULL DEFAULT 10
);

INSERT OR IGNORE INTO display_profile (
    id, name, is_active, auto_schedule_rule, theme, orientation, background_mode, dark_mode, font_scale
) VALUES
    (1, 'Normal', 1, 'NONE', 'DARK_EMERALD', 'HORIZONTAL', 'GRADIENT', 1, 100),
    (2, 'Vendredi', 0, 'FRIDAY', 'ROYAL_BLUE', 'HORIZONTAL', 'GRADIENT', 1, 100),
    (3, 'Ramadan', 0, 'RAMADAN', 'WARM_SAND', 'HORIZONTAL', 'GRADIENT', 1, 105),
    (4, 'Été', 0, 'NONE', 'CLASSIC_DARK', 'HORIZONTAL', 'GRADIENT', 1, 100);

-- Regles audio par evenement/priere.
CREATE TABLE IF NOT EXISTS audio_rule (
    event_key TEXT PRIMARY KEY,
    enabled INTEGER NOT NULL DEFAULT 1 CHECK (enabled IN (0, 1)),
    wav_file TEXT NOT NULL DEFAULT 'default.wav',
    volume INTEGER NOT NULL DEFAULT 80 CHECK (volume >= 0 AND volume <= 100),
    lead_minutes INTEGER NOT NULL DEFAULT 0 CHECK (lead_minutes >= 0 AND lead_minutes <= 60)
);

INSERT OR IGNORE INTO audio_rule (event_key, enabled, wav_file, volume, lead_minutes) VALUES
    ('FAJR', 1, 'default.wav', 80, 0),
    ('DHUHR', 1, 'default.wav', 80, 0),
    ('ASR', 1, 'default.wav', 80, 0),
    ('MAGHRIB', 1, 'default.wav', 80, 0),
    ('ISHA', 1, 'default.wav', 80, 0),
    ('JUMUAH', 1, 'default.wav', 85, 0),
    ('PRE_ADHAN', 1, 'default.wav', 70, 5),
    ('PRE_IQAMA', 1, 'default.wav', 70, 1),
    ('IQAMA', 1, 'default.wav', 80, 0),
    ('RAMADAN_IFTAR', 1, 'default.wav', 85, 0);

-- Planification de veille / extinction nocturne de l'ecran.
CREATE TABLE IF NOT EXISTS screen_schedule (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    enabled INTEGER NOT NULL DEFAULT 0 CHECK (enabled IN (0, 1)),
    sleep_after_isha_min INTEGER NOT NULL DEFAULT 45 CHECK (sleep_after_isha_min >= 5 AND sleep_after_isha_min <= 300),
    wake_before_fajr_min INTEGER NOT NULL DEFAULT 30 CHECK (wake_before_fajr_min >= 5 AND wake_before_fajr_min <= 180),
    custom_start TEXT,
    custom_end TEXT,
    dim_during_prayer INTEGER NOT NULL DEFAULT 1 CHECK (dim_during_prayer IN (0, 1))
);

INSERT OR IGNORE INTO screen_schedule (id, name, enabled, sleep_after_isha_min, wake_before_fajr_min, dim_during_prayer) VALUES
    (1, 'Veille nocturne', 0, 45, 30, 1);

-- Diaporama d'annonces (images / visuels).
CREATE TABLE IF NOT EXISTS slideshow_item (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    media_path TEXT NOT NULL,
    duration_seconds INTEGER NOT NULL DEFAULT 10 CHECK (duration_seconds >= 2 AND duration_seconds <= 300),
    start_date TEXT,
    end_date TEXT,
    display_order INTEGER NOT NULL DEFAULT 0,
    active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1))
);

-- Cache meteo local pour fonctionnement hors ligne.
CREATE TABLE IF NOT EXISTS weather_cache (
    cache_key TEXT PRIMARY KEY,
    temperature_c REAL NOT NULL,
    weather_code INTEGER NOT NULL,
    wind_kmh REAL NOT NULL DEFAULT 0,
    fetched_at TEXT NOT NULL
);

-- Raccourcis clavier et boutons discrets sur l'ecran.
CREATE TABLE IF NOT EXISTS shortcut_config (
    action_key TEXT PRIMARY KEY,
    key_stroke TEXT NOT NULL,
    show_overlay_button INTEGER NOT NULL DEFAULT 1 CHECK (show_overlay_button IN (0, 1))
);

INSERT OR IGNORE INTO shortcut_config (action_key, key_stroke, show_overlay_button) VALUES
    ('OPEN_ADMIN', 'ctrl alt A', 1),
    ('TOGGLE_FULLSCREEN', 'F11', 0),
    ('CYCLE_LANGUAGE', 'ctrl alt L', 1),
    ('CYCLE_PROFILE', 'ctrl alt P', 1),
    ('TOGGLE_MUTE', 'ctrl alt M', 1),
    ('TOGGLE_ORIENTATION', 'ctrl alt O', 0),
    ('RELOAD_CONFIG', 'F5', 0);

-- Nouveaux parametres par defaut (INSERT OR IGNORE : ne touche pas aux reglages deja personnalises).
INSERT OR IGNORE INTO setting (setting_key, setting_value, description, updated_at) VALUES
    ('ui.language', 'ar', 'Langue active par defaut (ISO)', datetime('now')),
    ('ui.time_format', '24H', 'Format horaire 12H ou 24H', datetime('now')),
    ('ui.numeral_style', 'WESTERN', 'Style des chiffres : WESTERN, ARABIC_INDIC, PERSIAN', datetime('now')),
    ('ui.show_hijri', 'true', 'Afficher la date hijri', datetime('now')),
    ('ui.show_gregorian', 'true', 'Afficher la date gregorienne', datetime('now')),
    ('ui.hijri_calendar_mode', 'MOROCCO_OFFICIAL', 'Mode hijri : MOROCCO_OFFICIAL ou UMM_AL_QURA', datetime('now')),
    ('ui.font_scale', '100', 'Facteur de taille des polices en pourcentage', datetime('now')),
    ('ui.dark_mode', 'true', 'Mode sombre actif', datetime('now')),
    ('ui.rotation_degrees', '0', 'Rotation affichage vertical : 0, 90 ou 270', datetime('now')),
    ('ui.background_mode', 'GRADIENT', 'Mode fond : GRADIENT, SOLID, IMAGE, FOLDER, PER_PRAYER', datetime('now')),
    ('ui.background_color', '#0A201A', 'Couleur unie de fond', datetime('now')),
    ('ui.background_folder', '', 'Dossier d images pour fond rotatif', datetime('now')),
    ('ui.background_opacity', '75', 'Opacite du voile sur image de fond (0-100)', datetime('now')),
    ('ui.show_quick_overlays', 'true', 'Afficher les boutons discrets a l ecran', datetime('now')),
    ('prayer.high_latitude_rule', 'NONE', 'Regle hautes latitudes : NONE, MIDNIGHT, ONE_SEVENTH, ANGLE_BASED', datetime('now')),
    ('prayer.use_fixed_schedule', 'false', 'Utiliser les horaires fixes importes s ils existent', datetime('now')),
    ('prayer.iqama_round_5', 'false', 'Arrondir l iqama aux 5 minutes superieures', datetime('now')),
    ('prayer.jumuah_khotba_time', '13:15', 'Heure de la khotba du vendredi', datetime('now')),
    ('prayer.jumuah_reminder_min', '15', 'Rappel en minutes avant Jumuah', datetime('now')),
    ('prayer.ramadan_mode', 'false', 'Mode Ramadan actif', datetime('now')),
    ('prayer.ramadan_isha_plus_min', '90', 'Isha fixe apres Maghrib pendant Ramadan', datetime('now')),
    ('prayer.ramadan_imsak_min', '10', 'Minutes Imsak avant Fajr', datetime('now')),
    ('prayer.ramadan_tarawih_time', '21:30', 'Heure indicative de Tarawih', datetime('now')),
    ('weather.enabled', 'true', 'Activer affichage meteo', datetime('now')),
    ('weather.unit', 'C', 'Unite temperature : C ou F', datetime('now')),
    ('weather.provider_url', 'https://api.open-meteo.com/v1/forecast', 'Fournisseur meteo configurable', datetime('now')),
    ('slideshow.enabled', 'false', 'Activer le mode diaporama', datetime('now')),
    ('slideshow.random_order', 'false', 'Ordre aleatoire des diapositives', datetime('now')),
    ('mosque.address', '', 'Adresse postale de la mosquee', datetime('now')),
    ('mosque.contact', 'contact@mosquee.local', 'Contact affiche dans la fenetre Contact / A propos', datetime('now'));
