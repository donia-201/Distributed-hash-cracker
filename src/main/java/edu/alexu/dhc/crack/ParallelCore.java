package edu.alexu.dhc.crack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * Lock-free multi-threaded search engine over a half-open range [start, end).
 * Each thread creates its own CandidateEngine instance and checks cancellation periodically.
 */
final class ParallelCore {

    static final class Result {
        final String found;
        final long hashesComputed;

        Result(String found, long hashesComputed) {
            this.found = found;
            this.hashesComputed = hashesComputed;
        }
    }

    private static final int CANCEL_CHECK_INTERVAL = 2000;

    private ParallelCore() {}

    static Result search(CandidateEngine engineTemplate,
                         long start,
                         long end,
                         int numThreads,
                         BooleanSupplier externallyCancelled) throws InterruptedException {
        if (engineTemplate == null) {
            throw new IllegalArgumentException("CandidateEngine template must not be null.");
        }
        if (externallyCancelled == null) {
            throw new IllegalArgumentException("Cancellation supplier must not be null.");
        }

        long total = end - start;
        if (start < 0 || total <= 0) {
            return new Result(null, 0L);
        }

        int requestedThreads = numThreads <= 0
                ? Runtime.getRuntime().availableProcessors()
                : numThreads;
        int threads = (int) Math.min(requestedThreads, total);

        AtomicBoolean foundFlag = new AtomicBoolean(false);
        AtomicReference<String> foundHolder = new AtomicReference<>(null);
        AtomicLong hashCounter = new AtomicLong(0L);

        long baseChunk = total / threads;
        long remainder = total % threads;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<?>> tasks = new ArrayList<>(threads);

        try {
            long currentStart = start;
            for (int t = 0; t < threads; t++) {
                long size = baseChunk + (t < remainder ? 1L : 0L);
                final long subStart = currentStart;
                final long subEnd = currentStart + size;
                currentStart = subEnd;

                tasks.add(pool.submit(() -> {
                    CandidateEngine localEngine = engineTemplate.newInstance();
                    long localCount = 0L;

                    for (long i = subStart; i < subEnd; i++) {
                        if ((i - subStart) % CANCEL_CHECK_INTERVAL == 0) {
                            if (foundFlag.get()
                                    || externallyCancelled.getAsBoolean()
                                    || Thread.currentThread().isInterrupted()) {
                                break;
                            }
                        }

                        String candidate = localEngine.indexToCandidate(i);
                        localCount++;

                        if (localEngine.matches(candidate)) {
                            if (foundFlag.compareAndSet(false, true)) {
                                foundHolder.set(candidate);
                            }
                            break;
                        }
                    }

                    hashCounter.addAndGet(localCount);
                }));
            }

            pool.shutdown();
            while (!pool.awaitTermination(200L, TimeUnit.MILLISECONDS)) {
                if (foundFlag.get() || externallyCancelled.getAsBoolean()) {
                    for (Future<?> f : tasks) {
                        f.cancel(true);
                    }
                    pool.shutdownNow();
                    break;
                }
            }
            pool.awaitTermination(5L, TimeUnit.SECONDS);

        } catch (InterruptedException e) {
            for (Future<?> f : tasks) {
                f.cancel(true);
            }
            pool.shutdownNow();
            Thread.currentThread().interrupt();
            throw e;
        } finally {
            if (!pool.isTerminated()) {
                pool.shutdownNow();
            }
        }

        return new Result(foundHolder.get(), hashCounter.get());
    }
}