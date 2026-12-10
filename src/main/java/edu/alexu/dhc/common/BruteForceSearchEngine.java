package edu.alexu.dhc.common;

import java.math.BigInteger;

public class BruteForceSearchEngine implements SearchEngine {

    // The character set used to generate candidate strings.
    private final String charset;

    // The required length of each candidate.
    private final int passwordLength;

    // The hash we want to compare against.
    private final String targetHash;

    // Store the total number of possible candidates.
    private final BigInteger totalCandidates;

    // Initialize the search engine with its required configuration.
    public BruteForceSearchEngine( String charset, int passwordLength, String targetHash) {

        // Reject an invalid character set or password length.
        if (charset == null || charset.isEmpty() || passwordLength <= 0) {
            throw new IllegalArgumentException("Invalid charset or password length.");
        }

        // Validate the target hash format.
        if (targetHash == null || !targetHash.matches("(?i)[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Target hash must be a valid SHA-256 hexadecimal string.");
        }

        // Store the configuration.
        this.charset = charset;
        this.passwordLength = passwordLength;
        this.targetHash = targetHash.toLowerCase();

        // Calculate the size of the complete candidate space.
        this.totalCandidates = BigInteger.valueOf(charset.length()).pow(passwordLength);
    }

    // Search only inside the range assigned to this Worker.
    @Override
    public SearchResult search(long startInclusive, long endExclusive, CancellationToken token) throws Exception {

        // Reject invalid ranges.
        if (startInclusive < 0 || endExclusive < startInclusive) {
            throw new IllegalArgumentException("Invalid search range.");
        }

        // Reject ranges extending beyond the candidate space.
        if (BigInteger.valueOf(endExclusive).compareTo(totalCandidates) > 0) {
            throw new IllegalArgumentException("Search range exceeds the candidate space.");
        }

        // Reject a missing cancellation token.
        if (token == null) {
            throw new IllegalArgumentException("Cancellation token cannot be null.");
        }

        // Process every index in the assigned half-open range.
        for (long index = startInclusive; index < endExclusive; index++) {

            // Stop immediately when cancellation is requested.
            if (token.isCancelled()) {
                return SearchResult.notFound();
            }

            // Convert the current index into its candidate string.
            String candidate = IndexConverter.indexToCandidate(BigInteger.valueOf(index),charset,passwordLength);

            // Calculate the SHA-256 hash of the candidate.
            String candidateHash = SHA256Hasher.hash(candidate);

            // Compare the calculated hash with the target hash.
            if (candidateHash.equalsIgnoreCase(targetHash)) {

                // Return the matching candidate.
                return SearchResult.found(candidate);
            }
        }

        // Return notFound when the complete assigned range is exhausted.
        return SearchResult.notFound();
    }
}
