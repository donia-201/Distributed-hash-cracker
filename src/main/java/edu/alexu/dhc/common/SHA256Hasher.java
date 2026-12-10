
package edu.alexu.dhc.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class SHA256Hasher {

    // Create a separate SHA-256 instance for each calling thread.
    public static MessageDigest createDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                "SHA-256 algorithm is not available.", e
            );
        }
    }

    // Hash a string using the supplied thread-local digest.
    public static String hash(String input, MessageDigest digest) {

        if (input == null || digest == null) {
            throw new IllegalArgumentException(
                "Input and digest cannot be null."
            );
        }

        // Convert the input string into UTF-8 bytes.
        byte[] inputBytes = input.getBytes(StandardCharsets.UTF_8);

        // Calculate the digest and convert it to lowercase hexadecimal.
        byte[] hashBytes = digest.digest(inputBytes);

        return HexFormat.of().formatHex(hashBytes);
    }

    // Keep the original method available for existing code and demos.
    public static String hash(String input) {

        return hash(input, createDigest());
    }
}
