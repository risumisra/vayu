package com.barbarik.vayu.security;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PinHasher {

    private static final int ITERATIONS = 12000;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;

    private PinHasher() {
    }

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    public static String hashPin(String pin, String saltBase64) {
        if (pin == null || saltBase64 == null) {
            return "";
        }
        try {
            byte[] salt = Base64.decode(saltBase64, Base64.NO_WRAP);
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean verifyPin(String candidate, String storedHashBase64, String saltBase64) {
        if (candidate == null || storedHashBase64 == null || saltBase64 == null || storedHashBase64.isEmpty()) {
            return false;
        }
        String computed = hashPin(candidate, saltBase64);
        if (computed.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(computed.getBytes(), storedHashBase64.getBytes());
    }
}
