package com.mosquee.model;

/**
 * Entree du journal d'audit tracant les actions de configuration et d'authentification.
 */
public record AuditLog(
        long id,
        String actor,
        String action,
        String entityType,
        String entityId,
        String oldValue,
        String newValue,
        String createdAt
) {
}
