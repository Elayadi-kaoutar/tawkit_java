package com.mosquee.service;

import com.mosquee.dao.AdminDao;
import com.mosquee.model.Admin;
import com.mosquee.util.PasswordHasher;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Gere l'authentification de l'administrateur unique :
 * creation initiale du mot de passe, verification PBKDF2 et blocage temporaire apres 5 echecs.
 */
public class AuthService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCKOUT_DURATION = Duration.ofMinutes(5);
    public static final int MIN_PASSWORD_LENGTH = 6;

    private final AdminDao adminDao;
    private final AuditService auditService;
    private final Clock clock;

    public AuthService(AdminDao adminDao, AuditService auditService) {
        this(adminDao, auditService, Clock.systemUTC());
    }

    public AuthService(AdminDao adminDao, AuditService auditService, Clock clock) {
        this.adminDao = adminDao;
        this.auditService = auditService;
        this.clock = clock;
    }

    public record AuthResult(boolean success, boolean locked, long lockRemainingSeconds, String message) {
    }

    public boolean isAdminConfigured() {
        return adminDao.findAdmin().isPresent();
    }

    public Optional<Admin> getAdmin() {
        return adminDao.findAdmin();
    }

    /**
     * Cree l'administrateur unique lors du premier lancement de l'application.
     */
    public void setupInitialAdmin(String username, char[] password) {
        if (isAdminConfigured()) {
            throw new IllegalStateException("Un compte administrateur existe deja.");
        }
        String cleanUser = (username == null || username.isBlank()) ? "admin" : username.trim();
        validateNewPassword(password);

        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(password, salt);
        adminDao.createAdmin(cleanUser, hash, salt, clock.instant());
        auditService.log(cleanUser, "ADMIN_INITIAL_SETUP", "admin", "1", null, cleanUser);
    }

    /**
     * Authentifie l'administrateur en appliquant le blocage temporaire apres 5 tentatives echouees.
     */
    public AuthResult authenticate(String username, char[] password) {
        Optional<Admin> optAdmin = adminDao.findAdmin();
        if (optAdmin.isEmpty()) {
            return new AuthResult(false, false, 0, "Aucun compte administrateur configure.");
        }

        Admin admin = optAdmin.get();
        Instant now = clock.instant();

        if (admin.lockedUntil() != null && now.isBefore(admin.lockedUntil())) {
            long remaining = Math.max(1L, Duration.between(now, admin.lockedUntil()).getSeconds());
            return new AuthResult(
                    false, true, remaining,
                    "Compte temporairement bloque. Reessayez dans " + remaining + " s."
            );
        }

        boolean userMatches = username != null && admin.username().equals(username.trim());
        boolean passwordMatches = userMatches
                && password != null
                && PasswordHasher.verify(password, admin.passwordSalt(), admin.passwordHash());

        if (passwordMatches) {
            if (admin.failedAttempts() > 0 || admin.lockedUntil() != null) {
                adminDao.updateLoginAttemptState(0, null, now);
            }
            auditService.log(admin.username(), "LOGIN_SUCCESS", "admin", "1", null, null);
            return new AuthResult(true, false, 0, "Connexion reussie.");
        }

        int newFailures = admin.failedAttempts() + 1;
        if (newFailures >= MAX_FAILED_ATTEMPTS) {
            Instant lockedUntil = now.plus(LOCKOUT_DURATION);
            adminDao.updateLoginAttemptState(newFailures, lockedUntil, now);
            auditService.log(admin.username(), "LOGIN_LOCKED", "admin", "1", null,
                    "Bloque apres " + newFailures + " echecs");
            return new AuthResult(
                    false, true, LOCKOUT_DURATION.getSeconds(),
                    "Trop de tentatives echouees. Acces bloque pendant " + LOCKOUT_DURATION.toMinutes() + " minutes."
            );
        }

        adminDao.updateLoginAttemptState(newFailures, null, now);
        auditService.log(admin.username(), "LOGIN_FAILED", "admin", "1", null,
                "Tentative " + newFailures + "/" + MAX_FAILED_ATTEMPTS);
        int remainingAttempts = MAX_FAILED_ATTEMPTS - newFailures;
        return new AuthResult(
                false, false, 0,
                "Identifiants invalides. Tentatives restantes : " + remainingAttempts + "."
        );
    }

    /**
     * Modifie le mot de passe administrateur apres verification de l'ancien.
     */
    public void changePassword(char[] currentPassword, char[] newPassword) {
        Admin admin = adminDao.findAdmin()
                .orElseThrow(() -> new IllegalStateException("Aucun compte administrateur configure."));
        if (currentPassword == null || !PasswordHasher.verify(currentPassword, admin.passwordSalt(), admin.passwordHash())) {
            throw new IllegalArgumentException("Le mot de passe actuel est incorrect.");
        }
        validateNewPassword(newPassword);

        String newSalt = PasswordHasher.generateSalt();
        String newHash = PasswordHasher.hash(newPassword, newSalt);
        adminDao.updatePassword(newHash, newSalt, clock.instant());
        auditService.log(admin.username(), "CHANGE_PASSWORD", "admin", "1", null, "Mot de passe modifie");
    }

    private void validateNewPassword(char[] password) {
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins " + MIN_PASSWORD_LENGTH + " caracteres.");
        }
    }
}
