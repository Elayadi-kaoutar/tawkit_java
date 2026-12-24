package com.mosquee.model;

import java.time.LocalDate;

/**
 * Annonce temporaire de la mosquee avec periode de validite et priorite.
 */
public record Announcement(
        long id,
        String title,
        String body,
        LocalDate startDate,
        LocalDate endDate,
        int priority,
        boolean active,
        String createdAt
) {
}
