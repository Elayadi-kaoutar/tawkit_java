package com.mosquee.model;

/**
 * Element de contenu (verset, invocation, adhkar, hadith ou rappel) stocke en base.
 */
public record ContentItem(
        long id,
        ContentCategory category,
        String arabicText,
        String translationFr,
        String sourceRef,
        boolean active,
        int displayOrder,
        String createdAt
) {
}
