package com.mosquee.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Base64;

/**
 * Outil de hachage securise par PBKDF2WithHmacSHA256 avec sel aleatoire.
 * Permet de ne jamais stocker de mot de passe en clair en base de donnees.
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_BYTES = 16;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /**
     * Genere un sel aleatoire encode en Base64.
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Calcule le hash PBKDF2 d'un mot de passe et efface le tableau de caracteres en memoire.
     */
    public static String hash(char[] password, String base64Salt) {
        byte[] salt = Base64.getDecoder().decode(base64Salt);
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] derived = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(derived);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Algorithme PBKDF2 indisponible sur cette JVM.", e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Verifie un mot de passe en temps constant pour eviter les attaques temporelles.
     */
    public static boolean verify(char[] candidatePassword, String base64Salt, String expectedHash) {
        char[] copy = Arrays.copyOf(candidatePassword, candidatePassword.length);
        try {
            String candidateHash = hash(copy, base64Salt);
            return MessageDigest.isEqual(
                    Base64.getDecoder().decode(candidateHash),
                    Base64.getDecoder().decode(expectedHash)
            );
        } finally {
            Arrays.fill(copy, '\0');
        }
    }
}
