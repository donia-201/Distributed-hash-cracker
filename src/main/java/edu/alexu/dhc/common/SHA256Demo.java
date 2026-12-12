package edu.alexu.dhc.common;

public class SHA256Demo {

    public static void main(String[] args) {

        // Test the SHA-256 hash of an empty string.
        String result1 = SHA256Hasher.hash("");

        System.out.println("Empty String:");
        System.out.println(result1);

        // Test the SHA-256 hash of the string z9x2a.
        String result2 = SHA256Hasher.hash("z9x2a");

        System.out.println("\nInput: z9x2a");
        System.out.println(result2);

        // Verify the output length.
        System.out.println("\nHash length: " + result2.length());
    }
}
