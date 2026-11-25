package com.finalyear.stepmap.utils;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class PasswordUtils {

    private static final String HASH_ALGORITHM = "pbkdf2-sha256";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int HASH_LENGTH = 32;

    private PasswordUtils() {
        // Prevent instantiation.
    }

    public static boolean verifyPassword(
            String password,
            String storedHash
    ) {
        if (password == null || storedHash == null) {
            return false;
        }

        String[] parts = storedHash.split("\\$", -1);

        if (parts.length != 4 || !HASH_ALGORITHM.equals(parts[0])) {
            return false;
        }

        byte[] salt = null;
        byte[] expectedHash = null;
        byte[] passwordBytes = null;
        byte[] calculatedHash = null;

        try {
            int iterations = Integer.parseInt(parts[1]);

            if (iterations <= 0 || iterations > 1_000_000) {
                return false;
            }

            salt = Base64.decode(parts[2], Base64.DEFAULT);
            expectedHash = Base64.decode(parts[3], Base64.DEFAULT);

            if (salt.length == 0 || expectedHash.length != HASH_LENGTH) {
                return false;
            }

            passwordBytes = password.getBytes(StandardCharsets.UTF_8);

            calculatedHash = deriveKey(
                    passwordBytes,
                    salt,
                    iterations,
                    HASH_LENGTH
            );

            return MessageDigest.isEqual(
                    expectedHash,
                    calculatedHash
            );

        } catch (IllegalArgumentException | GeneralSecurityException error) {
            return false;

        } finally {
            clear(passwordBytes);
            clear(salt);
            clear(expectedHash);
            clear(calculatedHash);
        }
    }

    private static byte[] deriveKey(
            byte[] password,
            byte[] salt,
            int iterations,
            int keyLength
    ) throws GeneralSecurityException {

        Mac mac = Mac.getInstance(HMAC_ALGORITHM);

        mac.init(new SecretKeySpec(password, HMAC_ALGORITHM));

        int hashLength = mac.getMacLength();
        int blockCount = (int) Math.ceil(
                (double) keyLength / hashLength
        );

        byte[] derivedKey = new byte[keyLength];
        byte[] blockInput = new byte[salt.length + 4];

        System.arraycopy(salt, 0, blockInput, 0, salt.length);

        int offset = 0;

        for (int block = 1; block <= blockCount; block++) {

            blockInput[salt.length] = (byte) (block >>> 24);
            blockInput[salt.length + 1] = (byte) (block >>> 16);
            blockInput[salt.length + 2] = (byte) (block >>> 8);
            blockInput[salt.length + 3] = (byte) block;

            byte[] u = mac.doFinal(blockInput);
            byte[] result = u.clone();

            for (int i = 1; i < iterations; i++) {
                u = mac.doFinal(u);

                for (int j = 0; j < hashLength; j++) {
                    result[j] ^= u[j];
                }
            }

            int bytesToCopy = Math.min(
                    hashLength,
                    keyLength - offset
            );

            System.arraycopy(
                    result, 0,
                    derivedKey, offset,
                    bytesToCopy
            );

            offset += bytesToCopy;

            clear(u);
            clear(result);
        }

        clear(blockInput);

        return derivedKey;
    }

    private static void clear(byte[] data) {
        if (data != null) {
            java.util.Arrays.fill(data, (byte) 0);
        }
    }
}
