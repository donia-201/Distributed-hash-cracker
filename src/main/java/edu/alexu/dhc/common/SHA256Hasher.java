package edu.alexu.dhc.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class SHA256Hasher {

    // Calculate the SHA-256 hash of a given input string.
    public static String hash(String input) {

        // Reject null input to avoid unexpected errors.
        if (input == null) {
            throw new IllegalArgumentException("Input cannot be null.");
        }

        try {

            // Create a SHA-256 MessageDigest instance.
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // Convert the input string into UTF-8 bytes.
            byte[] inputBytes = input.getBytes(StandardCharsets.UTF_8);

            // Calculate the SHA-256 digest.
            byte[] hashBytes = digest.digest(inputBytes);

            // Convert the resulting bytes into lowercase hexadecimal.
            return HexFormat.of().formatHex(hashBytes);

        } catch (NoSuchAlgorithmException e) {

            // SHA-256 should be available in standard Java installations.
            throw new IllegalStateException("SHA-256 algorithm is not available.", e);
        }
    }
}

