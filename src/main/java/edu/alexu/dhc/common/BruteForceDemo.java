
package edu.alexu.dhc.common;

import java.math.BigInteger;

public class BruteForceDemo {

    public static void main(String[] args) throws Exception {

        // Use the project's character set.
        String charset = "abcdefghijklmnopqrstuvwxyz0123456789";

        // Set the candidate length.
        int length = 5;

        // Choose a known candidate for this local test.
        String expectedCandidate = "z9x2a";

        // Generate its index.
        BigInteger index = IndexConverter.candidateToIndex(expectedCandidate, charset, length);

        // Generate its SHA-256 hash as the test target.
        String targetHash = SHA256Hasher.hash(expectedCandidate);

        // Create the actual search engine.
        BruteForceSearchEngine engine = new BruteForceSearchEngine(charset, length, targetHash);

        // Create a cancellation token.
        CancellationToken token = new CancellationToken();

        // Search only the one-index range containing our candidate.
        SearchResult result = engine.search(index.longValueExact(), index.add(BigInteger.ONE).longValueExact(), token);

        // Display the result.
        System.out.println("Expected: " + expectedCandidate);
        System.out.println("Found: " + result.found());
        System.out.println("Candidate: " + result.password());
    }
}
