
package edu.alexu.dhc.common;

import java.math.BigInteger;

public class BruteForceRangeDemo {

    public static void main(String[] args) throws Exception {

        String charset = "abcdefghijklmnopqrstuvwxyz0123456789";
        int length = 5;

        // Official medium test vector from the PDF.
        String expectedCandidate = "z9x2a";

        String targetHash ="4bb69746315810346f5e4262a0c4e3bc5ee6e609625c9afee2b32b9e06fbd75f";

        // Calculate the candidate's official index.
        BigInteger targetIndex = IndexConverter.candidateToIndex(
            expectedCandidate, charset, length
        );

        // Search a range containing the expected candidate.
        long start = targetIndex.subtract(BigInteger.valueOf(10000)).longValueExact();

        long end = targetIndex.longValueExact() + 1;

        BruteForceSearchEngine engine = new BruteForceSearchEngine(charset, length, targetHash);

        CancellationToken token = new CancellationToken();

        long startTime = System.currentTimeMillis();

        SearchResult result = engine.search(start, end, token);

        long elapsed = System.currentTimeMillis() - startTime;

        System.out.println("===== RANGE SEARCH TEST =====");
        System.out.println("Expected: " + expectedCandidate);
        System.out.println("Found: " + result.found());
        System.out.println("Candidate: " + result.password());
        System.out.println("Range: [" + start + ", " + end + ")");
        System.out.println("Elapsed: " + elapsed + " ms");

        System.out.println("TEST: " + (result.found() && expectedCandidate.equals(result.password())? "PASS" : "FAIL"));

        // Test exhaustion using a target that does not match this range.
        BruteForceSearchEngine missingEngine =
            new BruteForceSearchEngine(
                charset,
                length,
                "0000000000000000000000000000000000000000000000000000000000000000"
            );

        SearchResult missingResult = missingEngine.search(0, 10000, new CancellationToken());

        System.out.println("\n===== EXHAUSTION TEST =====");
        System.out.println("Found: " + missingResult.found());
        System.out.println("TEST: " + (!missingResult.found() ? "PASS" : "FAIL") );
    }
}

