package com.mosquee.util;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Dossier qui contient mosquee.db, sounds/ et rappels.txt. Dans l'ordre :
 * la propriete -Dmosquee.home, le dossier courant s'il contient deja une base
 * (installations existantes), le dossier du JAR, sinon le dossier courant.
 */
public final class AppPaths {

    private static final Path HOME = resolveHome(
            System.getProperty("mosquee.home"), Path.of("").toAbsolutePath(), jarDirectory());

    private AppPaths() {
    }

    public static Path resolve(String name) {
        return HOME.resolve(name);
    }

    static Path resolveHome(String override, Path workingDir, Path jarDir) {
        if (override != null && !override.isBlank()) {
            return Path.of(override).toAbsolutePath();
        }
        if (Files.exists(workingDir.resolve("mosquee.db")) || jarDir == null) {
            return workingDir;
        }
        return jarDir;
    }

    private static Path jarDirectory() {
        try {
            var source = AppPaths.class.getProtectionDomain().getCodeSource();
            if (source == null) {
                return null;
            }
            Path location = Path.of(source.getLocation().toURI());
            return location.toString().endsWith(".jar") ? location.getParent() : null;
        } catch (URISyntaxException | IllegalArgumentException | SecurityException e) {
            return null;
        }
    }
}
