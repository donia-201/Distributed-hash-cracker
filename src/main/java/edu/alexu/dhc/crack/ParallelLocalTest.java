package edu.alexu.dhc.crack;

import edu.alexu.dhc.common.CancellationToken;
import edu.alexu.dhc.common.SearchEngine;
import edu.alexu.dhc.common.SearchResult;
import java.math.BigInteger;
import java.util.Locale;

public class ParallelLocalTest {

    private static final String CHARSET = "abcdefghijklmnopqrstuvwxyz0123456789"; // N = 36

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);

        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("=== ParallelSearchEngine Integration Test (Team Contract) ===");
        System.out.println("Available logical cores: " + cores + "\n");

        runTestVector("Lower bound",
                "ed968e840d10d2d313a870bc131a4e2c311d7ad09bdf32b3418147221f51a6e2",
                5, "aaaaa", true);

        runTestVector("Medium run",
                "4bb69746315810346f5e4262a0c4e3bc5ee6e609625c9afee2b32b9e06fbd75f",
                5, "z9x2a", true);

        runTestVector("Upper bound",
                "fd5f56b40a79a385708428e7b32ab996a681080a166a2206e750eb4819186145",
                5, "99999", true);

        runTestVector("Exhaustion (NOT FOUND)",
                "0000000000000000000000000000000000000000000000000000000000000000",
                5, null, false);

        testCancellation();

        System.out.println("=== Benchmark: 1 thread vs " + cores + " threads ===");
        long keyspace = BigInteger.valueOf(CHARSET.length()).pow(5).longValueExact();
        Benchmark.run(CHARSET, 5, keyspace, 1);
    }

    private static void runTestVector(String name,
                                      String targetHashHex,
                                      int length,
                                      String expected,
                                      boolean shouldFind) throws Exception {
        System.out.println("--- Test: " + name + " ---");
        long keyspace = BigInteger.valueOf(CHARSET.length()).pow(length).longValueExact();

        CandidateEngine candidateEngine = new TeamCandidateEngine(CHARSET, length, targetHashHex);
        SearchEngine engine = new ParallelSearchEngine(candidateEngine);
        CancellationToken token = new CancellationToken();

        long startTime = System.nanoTime();
        SearchResult result = engine.search(0L, keyspace, token);
        double seconds = (System.nanoTime() - startTime) / 1_000_000_000.0;

        if (result.found()) {
            boolean correct = shouldFind && expected != null && expected.equals(result.password());
            System.out.println("  FOUND: " + result.password()
                    + "   (expected: " + expected + ")   "
                    + (correct ? "PASS" : "FAIL")
                    + "   time=" + String.format(Locale.US, "%.3f", seconds) + "s\n");
        } else {
            boolean correct = !shouldFind;
            System.out.println("  NOT FOUND   (expected: " + (shouldFind ? expected : "NOT FOUND") + ")   "
                    + (correct ? "PASS" : "FAIL")
                    + "   time=" + String.format(Locale.US, "%.3f", seconds) + "s\n");
        }
    }

    private static void testCancellation() throws Exception {
        System.out.println("--- Test: External CancellationToken stops the search ---");
        int length = 6;
        long keyspace = BigInteger.valueOf(CHARSET.length()).pow(length).longValueExact();
        String unreachableTarget = "0000000000000000000000000000000000000000000000000000000000000000";

        CandidateEngine candidateEngine = new TeamCandidateEngine(CHARSET, length, unreachableTarget);
        SearchEngine engine = new ParallelSearchEngine(candidateEngine);
        CancellationToken token = new CancellationToken();

        Thread canceller = new Thread(() -> {
            try {
                Thread.sleep(300L);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            token.cancel();
        });

        long startTime = System.nanoTime();
        canceller.start();
        SearchResult result = engine.search(0L, keyspace, token);
        double seconds = (System.nanoTime() - startTime) / 1_000_000_000.0;
        canceller.join();

        boolean pass = !result.found() && seconds < 1.0;
        System.out.println("  stopped after " + String.format(Locale.US, "%.3f", seconds)
                + "s (limit: 1.0s)   " + (pass ? "PASS" : "FAIL") + "\n");
    }
}