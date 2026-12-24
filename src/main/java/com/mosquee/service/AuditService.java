package com.mosquee.service;

import com.mosquee.dao.AuditLogDao;
import com.mosquee.model.AuditLog;

import java.time.Clock;
import java.util.List;

/**
 * Service charge de tracer toutes les operations sensibles dans audit_log.
 */
public class AuditService {

    private final AuditLogDao auditLogDao;
    private final Clock clock;

    public AuditService(AuditLogDao auditLogDao) {
        this(auditLogDao, Clock.systemUTC());
    }

    public AuditService(AuditLogDao auditLogDao, Clock clock) {
        this.auditLogDao = auditLogDao;
        this.clock = clock;
    }

    public void log(String actor, String action, String entityType, String entityId, String oldValue, String newValue) {
        AuditLog entry = new AuditLog(
                0L,
                actor,
                action,
                entityType,
                entityId,
                oldValue,
                newValue,
                clock.instant().toString()
        );
        auditLogDao.insert(entry);
    }

    public List<AuditLog> findRecent(int limit) {
        return auditLogDao.findRecent(limit);
    }
}
