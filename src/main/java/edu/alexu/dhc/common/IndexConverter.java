package edu.alexu.dhc.common;

import java.math.BigInteger;
import java.util.HashSet;
import java.util.Set;

public class IndexConverter {

    // Convert a numeric index into its corresponding candidate string.
    public static String indexToCandidate(BigInteger index, String charset, int length) {

        // Validate the input parameters before conversion.
        validateCharset(charset, length);

        // Calculate the total number of possible candidates.
        BigInteger total = BigInteger.valueOf(charset.length()).pow(length);

        // Reject indices outside the valid range [0, total).
        if (index == null || index.signum() < 0 || index.compareTo(total) >= 0) {
            throw new IllegalArgumentException("Index is outside the valid range.");
        }

        // Create a character array to store the resulting candidate.
        char[] candidate = new char[length];

        // Use the index as a number in the given character-set base.
        BigInteger base = BigInteger.valueOf(charset.length());
        BigInteger current = index;

        // Fill the candidate from right to left using base conversion.
        for (int position = length - 1; position >= 0; position--) {

            // Divide the current index by the base.
            BigInteger[] result = current.divideAndRemainder(base);

            // The remainder identifies the character at this position.
            int characterIndex = result[1].intValue();

            // Store the corresponding character.
            candidate[position] = charset.charAt(characterIndex);

            // Continue with the quotient for the next position.
            current = result[0];
        }

        // Return the generated candidate as a String.
        return new String(candidate);
    }

//=======================================================================================================================

    // Convert a candidate string back into its numeric index.
    public static BigInteger candidateToIndex(String candidate, String charset, int length) {

        // Validate candidate.
        if (candidate == null || candidate.length() != length) {
            throw new IllegalArgumentException("Candidate length is invalid.");
        }

        // Validate the character set.
        validateCharset(charset, length);

        // Start with index zero.
        BigInteger index = BigInteger.ZERO;

        // Use the character-set size as the numerical base.
        BigInteger base = BigInteger.valueOf(charset.length());

        // Process each character from left to right.
        for (int i = 0; i < candidate.length(); i++) {
            // Find the character's position in the character set.
            int digit = charset.indexOf(candidate.charAt(i));

            // Reject characters that do not belong to the character set.
            if (digit == -1) {
                throw new IllegalArgumentException("Invalid character in candidate.");
            }

            // Shift the previous value by one base position and add the new digit.
            index = index.multiply(base).add(BigInteger.valueOf(digit));
        }

        // Return the numeric index.
        return index;
    }

//=======================================================================================================================

    // Validate the character set and requested candidate length.
    private static void validateCharset(String charset, int length) {

        if (charset == null || charset.isEmpty()) {
            throw new IllegalArgumentException("Character set cannot be empty.");
        }

        if (length <= 0) {
            throw new IllegalArgumentException("Length must be positive.");
        }

        validateUniqueCharacters(charset);
    }

//=======================================================================================================================

    // Ensure that every character has a unique position in the character set.
    private static void validateUniqueCharacters(String charset) {

        Set<Character> uniqueCharacters = new HashSet<>();

        for (int i = 0; i < charset.length(); i++) {
            if (!uniqueCharacters.add(charset.charAt(i))) {
                throw new IllegalArgumentException("Character set must not contain duplicate characters.");
            }
        }
    }

//=======================================================================================================================

}

