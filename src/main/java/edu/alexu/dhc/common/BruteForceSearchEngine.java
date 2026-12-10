package edu.alexu.dhc.common;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;

public class BruteForceSearchEngine implements SearchEngine {

    private final String charset;
    private final int passwordLength;
    private final String targetHash;
    private final BigInteger totalCandidates;

    public BruteForceSearchEngine(String charset, int passwordLength, String targetHash) {

        // Validate the search configuration.
        if (charset == null || charset.isEmpty() || passwordLength <= 0) {
            throw new IllegalArgumentException("Invalid search configuration.");
        }

        // Prevent duplicate characters from producing ambiguous mappings.
        if (charset.chars().distinct().count() != charset.length()) {
            throw new IllegalArgumentException("Duplicate charset characters.");
        }

        // Validate the SHA-256 hexadecimal target.
        if (targetHash == null || !targetHash.matches("(?i)[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Invalid SHA-256 target.");
        }

        this.charset = charset;
        this.passwordLength = passwordLength;
        this.targetHash = targetHash.toLowerCase(Locale.ROOT);

        // Calculate the complete candidate-space size.
        this.totalCandidates = BigInteger.valueOf(charset.length()).pow(passwordLength);
    }

    @Override
    public SearchResult search(long startInclusive, long endExclusive, CancellationToken token) throws Exception {

        // Validate the assigned half-open range.
        if (startInclusive < 0 || endExclusive < startInclusive) {
            throw new IllegalArgumentException("Invalid search range.");
        }

        if (BigInteger.valueOf(endExclusive).compareTo(totalCandidates) > 0) {
            throw new IllegalArgumentException("Range exceeds candidate space.");
        }

        if (token == null) {
            throw new IllegalArgumentException("Cancellation token is null.");
        }

        // Return immediately if the range is empty or cancelled.
        if (startInclusive == endExclusive || token.isCancelled()) {
            return SearchResult.notFound();
        }

        // Determine how many local threads can process this range.
        long rangeSize = endExclusive - startInclusive;

        int threadCount = (int) Math.min(Runtime.getRuntime().availableProcessors(), rangeSize);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        ExecutorCompletionService<String> completionService = new ExecutorCompletionService<>(executor);

        // Shared result: only the first matching candidate is accepted.
        AtomicReference<String> foundCandidate = new AtomicReference<>();

        List<Future<String>> futures = new ArrayList<>();

        try {

            // Divide the range into balanced, non-overlapping sections.
            long baseSize = rangeSize / threadCount;
            long remainder = rangeSize % threadCount;

            long nextStart = startInclusive;

            for (int i = 0; i < threadCount; i++) {

                // Distribute remaining indices among the first threads.
                long chunkSize = baseSize + (i < remainder ? 1 : 0);

                long taskStart = nextStart;
                long taskEnd = taskStart + chunkSize;

                nextStart = taskEnd;

                // Each task creates and owns its own MessageDigest.
                Callable<String> task = () -> {

                    MessageDigest digest = SHA256Hasher.createDigest();

                    // Process only the range assigned to this thread.
                    for (long index = taskStart; index < taskEnd; index++) {

                        // Check cancellation and shared result periodically.
                        if (token.isCancelled() || foundCandidate.get() != null || Thread.currentThread().isInterrupted()) {
                            return null;
                        }

                        // Convert the numeric index into a candidate.
                        String candidate = IndexConverter.indexToCandidate(BigInteger.valueOf(index),charset, passwordLength
                        );

                        // Calculate the candidate's SHA-256 digest.
                        String candidateHash = SHA256Hasher.hash(candidate, digest);

                        // Accept the first matching candidate.
                        if (candidateHash.equals(targetHash)) {

                            if (foundCandidate.compareAndSet(null, candidate)) {
                                return candidate;
                            }

                            return null;
                        }
                    }

                    return null;
                };

                futures.add(completionService.submit(task));
            }

            // Collect completed tasks without waiting for a specific thread.
            for (int i = 0; i < threadCount; i++) {

                if (token.isCancelled()) {
                    return SearchResult.notFound();
                }

                Future<String> completed = completionService.take();
                String result = completed.get();

                // Stop the remaining tasks as soon as a match is found.
                if (result != null) {
                    return SearchResult.found(result);
                }
            }

            // No task found a matching candidate.
            return SearchResult.notFound();

        } catch (ExecutionException e) {

            // Expose the actual error raised inside a worker thread.
            throw new Exception("Parallel search task failed.", e.getCause());

        } finally {

            // Interrupt unfinished tasks and release the local thread pool.
            for (Future<String> future : futures) {
                if (!future.isDone()) {
                    future.cancel(true);
                }
            }

            executor.shutdownNow();
        }
    }
}
