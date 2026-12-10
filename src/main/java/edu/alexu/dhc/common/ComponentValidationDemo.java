
package edu.alexu.dhc.common;

import java.math.BigInteger;

public class ComponentValidationDemo {

    public static void main(String[] args) {

        String charset = "abcdefghijklmnopqrstuvwxyz0123456789";
        int length = 5;

        // Official test vectors from the project PDF.
        String[] candidates = { "aaaaa", "z9x2a", "99999" };

        String[] expectedHashes = {
            "ed968e840d10d2d313a870bc131a4e2c311d7ad09bdf32b3418147221f51a6e2",
            "4bb69746315810346f5e4262a0c4e3bc5ee6e609625c9afee2b32b9e06fbd75f",
            "fd5f56b40a79a385708428e7b32ab996a681080a166a2206e750eb4819186145"
        };

        BigInteger[] expectedIndices = { BigInteger.ZERO,  new BigInteger("43654176"),  new BigInteger("60466175")
        };

        System.out.println("===== COMPONENT VALIDATION =====");

        for (int i = 0; i < candidates.length; i++) {

            String candidate = candidates[i];

            // Test SHA-256.
            String actualHash = SHA256Hasher.hash(candidate);

            boolean hashPassed = actualHash.equals(expectedHashes[i]);

            // Test Candidate -> Index.
            BigInteger actualIndex = IndexConverter.candidateToIndex(candidate, charset, length);

            boolean indexPassed = actualIndex.equals(expectedIndices[i]);

            // Test Index -> Candidate.
            String convertedCandidate = IndexConverter.indexToCandidate(actualIndex, charset, length);

            boolean conversionPassed = convertedCandidate.equals(candidate);

            System.out.println("\nCandidate: " + candidate);
            System.out.println("Index: " + actualIndex);
            System.out.println("Hash: " + actualHash);
            System.out.println("Hash Length: " + actualHash.length());

            System.out.println("SHA-256: " + (hashPassed ? "PASS" : "FAIL"));

            System.out.println("Candidate To Index: " + (indexPassed ? "PASS" : "FAIL"));

            System.out.println("Index To Candidate: " + (conversionPassed ? "PASS" : "FAIL"));
        }

        // Test total search-space boundaries.
        BigInteger total = BigInteger.valueOf(charset.length()).pow(length);

        System.out.println("\n===== BOUNDARY TESTS =====");

        System.out.println("Total Candidates: " + total);

        System.out.println("First Candidate: " + IndexConverter.indexToCandidate(BigInteger.ZERO, charset, length));

        System.out.println("Last Candidate: " + IndexConverter.indexToCandidate( total.subtract(BigInteger.ONE), charset, length));

        System.out.println("\n===== VALIDATION COMPLETE =====");
    }
}
