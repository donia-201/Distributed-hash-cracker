package edu.alexu.dhc.crack;

import java.util.Locale;

/**
 * Benchmarks single-thread vs. multi-thread throughput (hashes/sec) on a full range
 * with a dummy unreachable target so all candidates in [0, rangeSize) are evaluated.
 */
public class Benchmark {

    private static final String DUMMY_TARGET =
            "0000000000000000000000000000000000000000000000000000000000000000";

    public static void run(String charset, int length, long rangeSize) throws InterruptedException {
        run(charset, length, rangeSize, 1);
    }

    public static void run(String charset, int length, long rangeSize, int iterations) throws InterruptedException {
        if (iterations <= 0) {
            throw new IllegalArgumentException("Iterations must be positive.");
        }

        int logicalCores = Runtime.getRuntime().availableProcessors();
        System.out.println("Available logical cores (JVM): " + logicalCores);
        System.out.println("Range size: " + rangeSize + " | Iterations per mode: " + iterations);

        CandidateEngine engine = new TeamCandidateEngine(charset, length, DUMMY_TARGET);

        long warmupEnd = Math.min(rangeSize, 50_000L);
        if (warmupEnd > 0) {
            ParallelCore.search(engine, 0L, warmupEnd, logicalCores, () -> false);
        }

        System.out.println("\n--- Single-thread baseline (1 thread) ---");
        double singleThreadRate = averageRate(engine, rangeSize, 1, iterations);

        System.out.println("\n--- Multi-thread (" + logicalCores + " threads) ---");
        double multiThreadRate = averageRate(engine, rangeSize, logicalCores, iterations);

        double speedup = singleThreadRate > 0 ? (multiThreadRate / singleThreadRate) : 0.0;
        System.out.println("\n=== Benchmark Summary ===");
        System.out.println("1 thread avg:      " + String.format(Locale.US, "%,.0f", singleThreadRate) + " hashes/sec");
        System.out.println(logicalCores + " threads avg: " + String.format(Locale.US, "%,.0f", multiThreadRate) + " hashes/sec");
        System.out.println("Speedup:           " + String.format(Locale.US, "%.2f", speedup) + "x");
    }

    private static double averageRate(CandidateEngine engine, long rangeSize, int threads, int iterations)
            throws InterruptedException {
        double sumRates = 0.0;
        for (int run = 1; run <= iterations; run++) {
            long startTime = System.nanoTime();
            ParallelCore.Result result = ParallelCore.search(engine, 0L, rangeSize, threads, () -> false);
            double elapsedSeconds = (System.nanoTime() - startTime) / 1_000_000_000.0;
            double rate = elapsedSeconds > 0 ? (result.hashesComputed / elapsedSeconds) : 0.0;
            sumRates += rate;

            System.out.println("  Run " + run
                    + ": hashes=" + result.hashesComputed
                    + "   time=" + String.format(Locale.US, "%.3f", elapsedSeconds) + "s"
                    + "   rate=" + String.format(Locale.US, "%,.0f", rate) + " hashes/sec");
        }
        double avg = sumRates / iterations;
        System.out.println("  Average (" + threads + " threads): " + String.format(Locale.US, "%,.0f", avg) + " hashes/sec");
        return avg;
    }
}