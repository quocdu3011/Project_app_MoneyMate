package com.example.moneymate.util;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Băm mã PIN bằng PBKDF2 với salt ngẫu nhiên, lưu dạng "salt:hash". */
public class PinHasher {
    private static final int ITERATIONS = 20_000;

    public static String hash(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(derive(pin, salt));
    }

    public static boolean verify(String pin, String stored) {
        int split = stored.indexOf(':');
        if (split < 0) return stored.equals(legacyHash(pin));
        byte[] salt = Base64.getDecoder().decode(stored.substring(0, split));
        return MessageDigest.isEqual(derive(pin, salt), Base64.getDecoder().decode(stored.substring(split + 1)));
    }

    private static byte[] derive(String pin, byte[] salt) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Định dạng SHA-256 không salt của phiên bản 1.0, giữ lại để mã PIN cũ vẫn dùng được. */
    static String legacyHash(String pin) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(pin.getBytes(StandardCharsets.UTF_8));
            return String.format("%064x", new BigInteger(1, hash));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
