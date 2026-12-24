package com.mosquee.model;

import java.time.Instant;

/**
 * Represente l'administrateur unique autorise a acceder au panneau de configuration.
 */
public record Admin(
        long id,
        String username,
        String passwordHash,
        String passwordSalt,
        int failedAttempts,
        Instant lockedUntil,
        String createdAt,
        String updatedAt
) {
}
