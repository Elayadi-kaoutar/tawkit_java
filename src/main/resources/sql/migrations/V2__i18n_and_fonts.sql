-- Migration V2 : tables i18n (langues, polices par script, traductions personnalisables en base).

CREATE TABLE IF NOT EXISTS languages (
    code TEXT PRIMARY KEY,
    native_name TEXT NOT NULL,
    rtl INTEGER NOT NULL DEFAULT 0 CHECK (rtl IN (0, 1)),
    preferred_font TEXT NOT NULL,
    default_numerals TEXT NOT NULL DEFAULT 'WESTERN' CHECK (default_numerals IN ('WESTERN', 'ARABIC_INDIC', 'PERSIAN')),
    enabled INTEGER NOT NULL DEFAULT 1 CHECK (enabled IN (0, 1))
);

CREATE TABLE IF NOT EXISTS translations (
    lang_code TEXT NOT NULL,
    msg_key TEXT NOT NULL,
    msg_value TEXT NOT NULL,
    PRIMARY KEY (lang_code, msg_key)
);

CREATE INDEX IF NOT EXISTS idx_translations_lang ON translations (lang_code);

INSERT OR IGNORE INTO languages (code, native_name, rtl, preferred_font, default_numerals, enabled) VALUES
    ('ar', 'العربية', 1, 'Amiri', 'ARABIC_INDIC', 1),
    ('fr', 'Français', 0, 'SansSerif', 'WESTERN', 1),
    ('en', 'English', 0, 'SansSerif', 'WESTERN', 1),
    ('es', 'Español', 0, 'SansSerif', 'WESTERN', 1),
    ('de', 'Deutsch', 0, 'SansSerif', 'WESTERN', 1),
    ('it', 'Italiano', 0, 'SansSerif', 'WESTERN', 1),
    ('pt', 'Português', 0, 'SansSerif', 'WESTERN', 1),
    ('nl', 'Nederlands', 0, 'SansSerif', 'WESTERN', 1),
    ('da', 'Dansk', 0, 'SansSerif', 'WESTERN', 1),
    ('no', 'Norsk', 0, 'SansSerif', 'WESTERN', 1),
    ('sv', 'Svenska', 0, 'SansSerif', 'WESTERN', 1),
    ('ru', 'Русский', 0, 'SansSerif', 'WESTERN', 1),
    ('uk', 'Українська', 0, 'SansSerif', 'WESTERN', 1),
    ('bg', 'Български', 0, 'SansSerif', 'WESTERN', 1),
    ('bs', 'Bosanski', 0, 'SansSerif', 'WESTERN', 1),
    ('sq', 'Shqip', 0, 'SansSerif', 'WESTERN', 1),
    ('tr', 'Türkçe', 0, 'SansSerif', 'WESTERN', 1),
    ('az', 'Azərbaycan', 0, 'SansSerif', 'WESTERN', 1),
    ('kk', 'Қазақша', 0, 'SansSerif', 'WESTERN', 1),
    ('ky', 'Кыргызча', 0, 'SansSerif', 'WESTERN', 1),
    ('uz', 'Oʻzbekcha', 0, 'SansSerif', 'WESTERN', 1),
    ('tk', 'Türkmençe', 0, 'SansSerif', 'WESTERN', 1),
    ('tg', 'Тоҷикӣ', 0, 'SansSerif', 'WESTERN', 1),
    ('fa', 'فارسی / دری', 1, 'Amiri', 'PERSIAN', 1),
    ('ps', 'پښتو', 1, 'Amiri', 'ARABIC_INDIC', 1),
    ('ku', 'کوردی', 1, 'Amiri', 'ARABIC_INDIC', 1),
    ('ug', 'ئۇيغۇرچە', 1, 'Amiri', 'WESTERN', 1),
    ('hi', 'हिन्दी', 0, 'Nirmala UI', 'WESTERN', 1),
    ('ur', 'اردو', 1, 'Amiri', 'ARABIC_INDIC', 1),
    ('ta', 'தமிழ்', 0, 'Nirmala UI', 'WESTERN', 1),
    ('si', 'සිංහල', 0, 'Nirmala UI', 'WESTERN', 1),
    ('th', 'ไทย', 0, 'Leelawadee UI', 'WESTERN', 1),
    ('zh', '中文', 0, 'Microsoft YaHei', 'WESTERN', 1),
    ('ja', '日本語', 0, 'Yu Gothic', 'WESTERN', 1),
    ('ko', '한국어', 0, 'Malgun Gothic', 'WESTERN', 1),
    ('km', 'ខ្មែរ', 0, 'Leelawadee UI', 'WESTERN', 1),
    ('id', 'Bahasa Indonesia', 0, 'SansSerif', 'WESTERN', 1),
    ('ms', 'Bahasa Melayu', 0, 'SansSerif', 'WESTERN', 1),
    ('sw', 'Kiswahili', 0, 'SansSerif', 'WESTERN', 1),
    ('ha', 'Hausa', 0, 'SansSerif', 'WESTERN', 1),
    ('wo', 'Wolof', 0, 'SansSerif', 'WESTERN', 1),
    ('so', 'Soomaali', 0, 'SansSerif', 'WESTERN', 1),
    ('am', 'አማርኛ', 0, 'Ebrima', 'WESTERN', 1),
    ('om', 'Afaan Oromoo', 0, 'SansSerif', 'WESTERN', 1),
    ('fil', 'Filipino', 0, 'SansSerif', 'WESTERN', 1);
