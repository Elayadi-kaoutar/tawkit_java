package com.mosquee.ui;

import com.mosquee.model.ThemeType;
import com.mosquee.service.I18nService;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Definit les palettes de couleurs (mode sombre et mode clair) et la resolution de polices.
 */
public record ThemePalette(
        Color background,
        Color backgroundSecondary,
        Color cardBackground,
        Color cardHighlight,
        Color cardBorder,
        Color accent,
        Color textPrimary,
        Color textSecondary,
        Color bannerBackground,
        Color announcementAccent
) {

    private static final String PREFERRED_ARABIC_FONT = resolveArabicFontName();

    public static ThemePalette forTheme(ThemeType theme) {
        return forTheme(theme, true);
    }

    public static ThemePalette forTheme(ThemeType theme, boolean darkMode) {
        if (!darkMode) {
            return lightPalette(theme);
        }
        return switch (theme) {
            case DARK_EMERALD -> new ThemePalette(
                    new Color(10, 32, 26),
                    new Color(16, 52, 42),
                    new Color(18, 58, 47, 220),
                    new Color(28, 92, 73, 240),
                    new Color(52, 130, 104),
                    new Color(230, 190, 95),
                    new Color(245, 248, 245),
                    new Color(180, 210, 198),
                    new Color(8, 24, 20, 235),
                    new Color(235, 168, 52)
            );
            case ROYAL_BLUE -> new ThemePalette(
                    new Color(12, 24, 48),
                    new Color(22, 44, 84),
                    new Color(24, 46, 86, 220),
                    new Color(38, 74, 136, 240),
                    new Color(74, 118, 190),
                    new Color(242, 201, 104),
                    new Color(244, 247, 252),
                    new Color(184, 204, 235),
                    new Color(9, 18, 36, 235),
                    new Color(245, 165, 65)
            );
            case WARM_SAND -> new ThemePalette(
                    new Color(44, 34, 24),
                    new Color(68, 52, 36),
                    new Color(74, 58, 41, 225),
                    new Color(108, 82, 54, 242),
                    new Color(176, 140, 88),
                    new Color(245, 210, 128),
                    new Color(252, 246, 236),
                    new Color(224, 204, 174),
                    new Color(34, 26, 18, 238),
                    new Color(235, 152, 62)
            );
            case CLASSIC_DARK -> new ThemePalette(
                    new Color(16, 18, 22),
                    new Color(30, 34, 40),
                    new Color(32, 36, 44, 225),
                    new Color(52, 60, 74, 242),
                    new Color(96, 108, 128),
                    new Color(102, 204, 170),
                    new Color(246, 248, 250),
                    new Color(180, 188, 198),
                    new Color(12, 14, 18, 238),
                    new Color(240, 176, 70)
            );
        };
    }

    private static ThemePalette lightPalette(ThemeType theme) {
        Color accent = switch (theme) {
            case ROYAL_BLUE -> new Color(24, 72, 150);
            case WARM_SAND -> new Color(150, 96, 28);
            case CLASSIC_DARK -> new Color(36, 118, 92);
            case DARK_EMERALD -> new Color(18, 108, 78);
        };
        return new ThemePalette(
                new Color(243, 245, 242),
                new Color(226, 234, 229),
                new Color(255, 255, 255, 235),
                new Color(230, 245, 238, 248),
                new Color(165, 185, 175),
                accent,
                new Color(24, 34, 30),
                new Color(82, 98, 90),
                new Color(252, 252, 250, 240),
                new Color(196, 86, 24)
        );
    }

    public static Font arabicFont(int style, int size) {
        return new Font(PREFERRED_ARABIC_FONT, style, size);
    }

    public static Font latinFont(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    public static Font uiFont(I18nService i18n, int style, int baseSize, int fontScalePercent, String sampleText) {
        int scaledSize = Math.max(10, Math.round(baseSize * (fontScalePercent / 100.0f)));
        if (i18n == null) {
            return latinFont(style, scaledSize);
        }
        return i18n.resolveFont(style, scaledSize, sampleText);
    }

    private static String resolveArabicFontName() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
        ));
        for (String candidate : new String[]{"Amiri", "Traditional Arabic", "Scheherazade New", "Arabic Typesetting", "Arial"}) {
            if (available.contains(candidate)) {
                return candidate;
            }
        }
        return Font.SERIF;
    }
}
