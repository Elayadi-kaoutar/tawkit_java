-- Donnees initiales par defaut (INSERT OR IGNORE pour rester idempotent a chaque demarrage).
-- Le compte admin n'est pas cree ici : il sera cree par l'utilisateur au premier lancement.

INSERT OR IGNORE INTO setting (setting_key, setting_value, description, updated_at) VALUES
    ('mosque.name', 'Mosquee Al-Nour', 'Nom affiche de la mosquee', datetime('now')),
    ('mosque.city', 'Fes', 'Nom de la ville de reference', datetime('now')),
    ('mosque.latitude', '34.0331', 'Latitude decimale de la mosquee', datetime('now')),
    ('mosque.longitude', '-5.0003', 'Longitude decimale de la mosquee', datetime('now')),
    ('mosque.timezone', 'Africa/Casablanca', 'Identifiant IANA du fuseau horaire', datetime('now')),

    ('prayer.method', 'CUSTOM', 'Methode de calcul : MWL, UOIF, UMM_AL_QURA, EGYPT, CUSTOM', datetime('now')),
    ('prayer.custom_fajr_angle', '19.0', 'Angle du soleil pour Fajr (methode CUSTOM)', datetime('now')),
    ('prayer.custom_isha_angle', '17.0', 'Angle du soleil pour Isha (methode CUSTOM)', datetime('now')),
    ('prayer.asr_method', 'STANDARD', 'Methode Asr : STANDARD (ombre x1) ou HANAFI (ombre x2)', datetime('now')),

    ('prayer.offset.FAJR', '0', 'Decalage manuel en minutes pour Fajr', datetime('now')),
    ('prayer.offset.CHOUROUQ', '0', 'Decalage manuel en minutes pour Chourouq', datetime('now')),
    ('prayer.offset.DHUHR', '0', 'Decalage manuel en minutes pour Dhuhr', datetime('now')),
    ('prayer.offset.ASR', '0', 'Decalage manuel en minutes pour Asr', datetime('now')),
    ('prayer.offset.MAGHRIB', '0', 'Decalage manuel en minutes pour Maghrib', datetime('now')),
    ('prayer.offset.ISHA', '0', 'Decalage manuel en minutes pour Isha', datetime('now')),

    ('hijri.adjustment_days', '0', 'Ajustement manuel Hijri (-1, 0 ou +1 jour)', datetime('now')),

    ('scheduler.pre_adhan_minutes', '5', 'Minutes avant adhan pour passer en etat AVANT_ADHAN', datetime('now')),
    ('scheduler.adhan_duration_seconds', '180', 'Duree de l etat ADHAN en secondes', datetime('now')),
    ('scheduler.prayer_dim_minutes', '10', 'Duree d assombrissement pendant la priere en minutes', datetime('now')),

    ('audio.adhan_file', 'default.wav', 'Fichier WAV joue lors de l adhan', datetime('now')),
    ('audio.volume', '80', 'Volume audio de 0 a 100', datetime('now')),
    ('audio.pre_adhan_beep', 'true', 'Activer le bip avant l adhan (true/false)', datetime('now')),

    ('ui.orientation', 'HORIZONTAL', 'Orientation ecran : HORIZONTAL ou VERTICAL', datetime('now')),
    ('ui.theme', 'DARK_EMERALD', 'Theme visuel de l ecran d affichage', datetime('now')),
    ('ui.background_image', '', 'Chemin optionnel vers une image de fond', datetime('now')),

    ('content.rotation_seconds', '15', 'Duree d affichage de chaque element du bandeau', datetime('now')),
    ('config.schema_version', '1', 'Version du schema de configuration pour export/import', datetime('now'));

-- Regles d'iqama par defaut (Chourouq n'a pas d'iqama).
INSERT OR IGNORE INTO iqama_rule (prayer_name, mode, offset_minutes, fixed_time, updated_at) VALUES
    ('FAJR', 'OFFSET', 20, NULL, datetime('now')),
    ('DHUHR', 'OFFSET', 15, NULL, datetime('now')),
    ('ASR', 'OFFSET', 15, NULL, datetime('now')),
    ('MAGHRIB', 'OFFSET', 5, NULL, datetime('now')),
    ('ISHA', 'OFFSET', 15, NULL, datetime('now')),
    ('JUMUAH', 'FIXED', 0, '13:30', datetime('now'));

-- Contenus initiaux non coraniques (les versets du Coran sont importes via un fichier Tanzil verifie).
INSERT OR IGNORE INTO content_item (id, category, arabic_text, translation_fr, source_ref, active, display_order, created_at) VALUES
    (1, 'INVOCATION', 'اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ', 'O Allah, aide-moi a T''invoquer, a Te remercier et a T''adorer de la meilleure maniere.', 'Abou Dawoud / An-Nasa''i', 1, 1, datetime('now')),
    (2, 'ADHKAR_APRES_PRIERE', 'سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَاللَّهُ أَكْبَرُ', 'Gloire a Allah, louange a Allah, Allah est le Plus Grand (33 fois apres la priere).', 'Sahih Muslim', 1, 2, datetime('now')),
    (3, 'RAPPEL_VENDREDI', 'الصلاة على النبي ﷺ وقراءة سورة الكهف يوم الجمعة', 'Vendredi : pensez a lire la sourate Al-Kahf et a multiplier les prieres sur le Prophete ﷺ.', 'Rappel du vendredi', 1, 3, datetime('now')),
    (4, 'RAPPEL_JOURS_BLANCS', 'صيام الأيام البيض : ١٣ و ١٤ و ١٥ من الشهر الهجري', 'Jours blancs (13, 14, 15 du mois hijri) : rappel du jeune recommande.', 'Rappel des jours blancs', 1, 4, datetime('now'));


-- Annonce d'accueil par defaut.
INSERT OR IGNORE INTO announcement (id, title, body, start_date, end_date, priority, active, created_at) VALUES
    (1, 'Bienvenue a la mosquee', 'Merci de mettre vos telephones en mode silencieux avant d''entrer dans la salle de priere.', '2025-01-01', '2030-12-31', 1, 1, datetime('now'));

-- Retire la mention du raccourci admin des annonces deja enregistrees.
UPDATE announcement SET body = REPLACE(body, ' (Admin : Ctrl+Alt+A)', '') WHERE body LIKE '%(Admin : Ctrl+Alt+A)%';