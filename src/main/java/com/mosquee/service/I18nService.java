package com.mosquee.service;

import com.mosquee.dao.LanguageDao;
import com.mosquee.model.LanguageInfo;
import com.mosquee.model.NumeralStyle;
import com.mosquee.model.PrayerName;

import java.awt.ComponentOrientation;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Service de traduction multilingue (i18n) simple et complet.
 * Charge les fichiers /i18n/messages_<code>.properties en UTF-8 puis applique
 * les surcharges de la table SQLite `translations`, avec repli automatique vers EN puis AR.
 */
public class I18nService {

    private static final String DEFAULT_LANG = "ar";
    private static final String FALLBACK_EN = "en";
    private static final String FALLBACK_AR = "ar";

    private static final String[] FONT_FALLBACKS = {
            "Amiri", "Traditional Arabic", "Scheherazade New",
            "Nirmala UI", "Leelawadee UI", "Microsoft YaHei",
            "Yu Gothic", "Malgun Gothic", "Ebrima",
            "Segoe UI", "Arial", Font.SANS_SERIF, Font.DIALOG
    };

    private final LanguageDao languageDao;
    private final Map<String, Map<String, String>> cacheByLang = new HashMap<>();
    private final Set<String> availableFonts;

    private String currentLang = DEFAULT_LANG;
    private LanguageInfo currentInfo;
    private NumeralStyle numeralStyle = NumeralStyle.WESTERN;

    public I18nService(LanguageDao languageDao) {
        this.languageDao = languageDao;
        this.availableFonts = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
        ));
        // Precharge les deux langues de repli des le demarrage.
        loadLanguageBundle(FALLBACK_AR);
        loadLanguageBundle(FALLBACK_EN);
        setLanguage(DEFAULT_LANG);
    }

    /**
     * Change la langue active a chaud sans redemarrage.
     */
    public synchronized void setLanguage(String langCode) {
        String normalized = (langCode == null || langCode.isBlank())
                ? DEFAULT_LANG
                : langCode.trim().toLowerCase(Locale.ROOT);
        LanguageInfo info = languageDao.findByCode(normalized).orElse(null);
        if (info == null) {
            normalized = DEFAULT_LANG;
            info = languageDao.findByCode(DEFAULT_LANG).orElse(
                    new LanguageInfo(DEFAULT_LANG, "العربية", true, "Amiri", NumeralStyle.ARABIC_INDIC, true)
            );
        }
        this.currentLang = normalized;
        this.currentInfo = info;
        loadLanguageBundle(normalized);
    }

    /**
     * Recharge les traductions de la langue courante (utile apres modification en base).
     */
    public synchronized void reload() {
        cacheByLang.clear();
        loadLanguageBundle(FALLBACK_AR);
        loadLanguageBundle(FALLBACK_EN);
        loadLanguageBundle(currentLang);
    }

    public String getCurrentLanguageCode() {
        return currentLang;
    }

    public LanguageInfo getCurrentLanguageInfo() {
        return currentInfo;
    }

    public boolean isRtl() {
        return currentInfo != null && currentInfo.rtl();
    }

    public ComponentOrientation getComponentOrientation() {
        return isRtl() ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT;
    }

    public NumeralStyle getNumeralStyle() {
        return numeralStyle;
    }

    public void setNumeralStyle(NumeralStyle numeralStyle) {
        this.numeralStyle = numeralStyle != null ? numeralStyle : NumeralStyle.WESTERN;
    }

    public List<LanguageInfo> getAvailableLanguages() {
        return languageDao.findAllEnabled();
    }

    /**
     * Traduit une cle avec repli automatique : langue courante -> EN -> AR -> cle brute.
     */
    public String t(String key) {
        if (key == null) {
            return "";
        }
        String val = lookup(currentLang, key);
        if (val != null) {
            return val;
        }
        if (!FALLBACK_EN.equals(currentLang)) {
            val = lookup(FALLBACK_EN, key);
            if (val != null) {
                return val;
            }
        }
        if (!FALLBACK_AR.equals(currentLang)) {
            val = lookup(FALLBACK_AR, key);
            if (val != null) {
                return val;
            }
        }
        return key;
    }

    /**
     * Traduit une cle parametree (ex: "{0} minutes").
     */
    public String t(String key, Object... args) {
        String pattern = t(key);
        if (args == null || args.length == 0) {
            return pattern;
        }
        try {
            return MessageFormat.format(pattern, args);
        } catch (IllegalArgumentException e) {
            return pattern;
        }
    }

    public String prayerName(PrayerName prayer) {
        return prayer == null ? "" : t("prayer." + prayer.name());
    }

    public String hijriMonth(int month1To12) {
        int m = Math.max(1, Math.min(12, month1To12));
        return t("hijri.month." + m);
    }

    public String gregorianMonth(int month1To12) {
        int m = Math.max(1, Math.min(12, month1To12));
        return t("greg.month." + m);
    }

    public String dayOfWeek(DayOfWeek day) {
        return day == null ? "" : t("day." + day.getValue());
    }

    /**
     * Convertit les chiffres occidentaux 0..9 vers les chiffres arabes-indiens ou persans selon l'option.
     */
    public String formatDigits(String text) {
        if (text == null || text.isEmpty() || numeralStyle == NumeralStyle.WESTERN) {
            return text == null ? "" : text;
        }
        char zeroChar = numeralStyle == NumeralStyle.ARABIC_INDIC ? '\u0660' : '\u06F0';
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append((char) (zeroChar + (c - '0')));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Choisit une police capable d'afficher le texte donne en priorisant la police configuree en base.
     */
    public Font resolveFont(int style, int size, String sampleText) {
        List<String> candidates = new ArrayList<>();
        if (currentInfo != null && currentInfo.preferredFont() != null && !currentInfo.preferredFont().isBlank()) {
            candidates.add(currentInfo.preferredFont());
        }
        candidates.addAll(Arrays.asList(FONT_FALLBACKS));

        for (String family : candidates) {
            if (!availableFonts.contains(family)
                    && !Font.SANS_SERIF.equals(family)
                    && !Font.SERIF.equals(family)
                    && !Font.DIALOG.equals(family)) {
                continue;
            }
            Font candidate = new Font(family, style, size);
            if (sampleText == null || sampleText.isBlank() || candidate.canDisplayUpTo(sampleText) == -1) {
                return candidate;
            }
        }
        return new Font(Font.DIALOG, style, size);
    }

    /**
     * Retourne la police preferee de la langue courante pour les textes generaux.
     */
    public Font resolveDefaultFont(int style, int size) {
        return resolveFont(style, size, currentInfo != null ? currentInfo.nativeName() : null);
    }

    private String lookup(String langCode, String key) {
        Map<String, String> map = cacheByLang.get(langCode);
        if (map == null) {
            map = loadLanguageBundle(langCode);
        }
        return map.get(key);
    }

    private Map<String, String> loadLanguageBundle(String langCode) {
        Map<String, String> merged = new HashMap<>();
        String resourcePath = "/i18n/messages_" + langCode + ".properties";
        try (InputStream in = I18nService.class.getResourceAsStream(resourcePath)) {
            if (in != null) {
                Properties props = new Properties();
                try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    props.load(reader);
                }
                for (String name : props.stringPropertyNames()) {
                    merged.put(name, props.getProperty(name));
                }
            }
        } catch (IOException ignored) {
            // En cas d'erreur de lecture, on utilise les traductions en base ou le repli EN/AR.
        }

        // Les traductions personnalisees en base SQLite sont prioritaires sur les fichiers.
        merged.putAll(languageDao.findTranslations(langCode));
        cacheByLang.put(langCode, merged);
        return merged;
    }
}
