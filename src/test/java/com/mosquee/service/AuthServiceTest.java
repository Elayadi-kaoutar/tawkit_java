package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AdminDao;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.model.Admin;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldHashPasswordAndLockOutAfterFiveFailedAttempts() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("auth.db").toString());
        new DatabaseInitializer(manager).initialize();

        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-11-26T10:00:00Z"));
        Clock clock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now.get();
            }
        };

        AdminDao adminDao = new AdminDao(manager);
        AuthService authService = new AuthService(adminDao, new AuditService(new AuditLogDao(manager), clock), clock);

        assertFalse(authService.isAdminConfigured());
        authService.setupInitialAdmin("admin", "Secret123!".toCharArray());
        assertTrue(authService.isAdminConfigured());

        Admin stored = adminDao.findAdmin().orElseThrow();
        assertNotEquals("Secret123!", stored.passwordHash());

        // 4 echecs : pas encore bloque.
        for (int i = 0; i < 4; i++) {
            AuthService.AuthResult res = authService.authenticate("admin", "Mauvais".toCharArray());
            assertFalse(res.success());
            assertFalse(res.locked());
        }

        // 5e echec : declenche le blocage de 5 minutes.
        AuthService.AuthResult fifth = authService.authenticate("admin", "Mauvais".toCharArray());
        assertFalse(fifth.success());
        assertTrue(fifth.locked());

        // Meme avec le bon mot de passe pendant le blocage, la connexion est refusee.
        AuthService.AuthResult whileLocked = authService.authenticate("admin", "Secret123!".toCharArray());
        assertFalse(whileLocked.success());
        assertTrue(whileLocked.locked());

        // Apres 6 minutes, le blocage est leve.
        now.set(now.get().plusSeconds(360));
        AuthService.AuthResult afterUnlock = authService.authenticate("admin", "Secret123!".toCharArray());
        assertTrue(afterUnlock.success());
        assertFalse(afterUnlock.locked());

        // Changement de mot de passe.
        authService.changePassword("Secret123!".toCharArray(), "NouveauMotDePasse!".toCharArray());
        assertTrue(authService.authenticate("admin", "NouveauMotDePasse!".toCharArray()).success());
        assertFalse(authService.authenticate("admin", "Secret123!".toCharArray()).success());
    }
}
