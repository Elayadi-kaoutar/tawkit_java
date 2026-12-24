-- Schema complet de la base SQLite pour l'application Ecran de Mosquee.
-- Les dates et horodatages sont stockes en texte ISO-8601 (standard et lisible en SQLite).

-- 1. Administrateur unique : la contrainte id = 1 garantit au niveau SQL qu'un seul compte existe.
CREATE TABLE IF NOT EXISTS admin (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    password_salt TEXT NOT NULL,
    failed_attempts INTEGER NOT NULL DEFAULT 0 CHECK (failed_attempts >= 0),
    locked_until TEXT,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

-- 2. Parametres generaux sous forme cle / valeur (aucune valeur metier figee dans le code).
CREATE TABLE IF NOT EXISTS setting (
    setting_key TEXT PRIMARY KEY,
    setting_value TEXT NOT NULL,
    description TEXT,
    updated_at TEXT NOT NULL
);

-- 3. Regles d'iqama par priere (delai apres adhan OU heure fixe, plus regle du vendredi).
CREATE TABLE IF NOT EXISTS iqama_rule (
    prayer_name TEXT PRIMARY KEY CHECK (prayer_name IN ('FAJR', 'DHUHR', 'ASR', 'MAGHRIB', 'ISHA', 'JUMUAH')),
    mode TEXT NOT NULL CHECK (mode IN ('OFFSET', 'FIXED')),
    offset_minutes INTEGER NOT NULL DEFAULT 10 CHECK (offset_minutes >= 0 AND offset_minutes <= 180),
    fixed_time TEXT,
    updated_at TEXT NOT NULL
);

-- 4. Contenus affiches en rotation dans le bandeau (versets, invocations, adhkar, hadiths, rappels).
CREATE TABLE IF NOT EXISTS content_item (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    category TEXT NOT NULL CHECK (
        category IN (
            'VERSET',
            'INVOCATION',
            'ADHKAR_APRES_PRIERE',
            'HADITH',
            'RAPPEL_VENDREDI',
            'RAPPEL_JOURS_BLANCS'
        )
    ),
    arabic_text TEXT NOT NULL,
    translation_fr TEXT,
    source_ref TEXT NOT NULL,
    active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_content_item_active_category
    ON content_item (active, category, display_order);

-- 5. Annonces temporaires de la mosquee (prioritaires sur la rotation normale).
CREATE TABLE IF NOT EXISTS announcement (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    start_date TEXT NOT NULL,
    end_date TEXT NOT NULL,
    priority INTEGER NOT NULL DEFAULT 1 CHECK (priority >= 1),
    active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    created_at TEXT NOT NULL,
    CHECK (end_date >= start_date)
);

CREATE INDEX IF NOT EXISTS idx_announcement_active_dates
    ON announcement (active, start_date, end_date, priority);

-- 6. Journal d'audit : trace qui a modifie quel parametre ou contenu, et quand.
CREATE TABLE IF NOT EXISTS audit_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    actor TEXT NOT NULL,
    action TEXT NOT NULL,
    entity_type TEXT NOT NULL,
    entity_id TEXT,
    old_value TEXT,
    new_value TEXT,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_log_created_at
    ON audit_log (created_at);

CREATE INDEX IF NOT EXISTS idx_audit_log_entity
    ON audit_log (entity_type, created_at);
