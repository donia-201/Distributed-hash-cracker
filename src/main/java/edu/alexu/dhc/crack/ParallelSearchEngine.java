package edu.alexu.dhc.crack;

import edu.alexu.dhc.common.CancellationToken;
import edu.alexu.dhc.common.SearchEngine;
import edu.alexu.dhc.common.SearchResult;

/**
 * Team-facing SearchEngine implementation backed by ParallelCore and CandidateEngine.
 */
public class ParallelSearchEngine implements SearchEngine {

    private final CandidateEngine engineTemplate;
    private final int numThreads;

    public ParallelSearchEngine(CandidateEngine engineTemplate) {
        this(engineTemplate, Runtime.getRuntime().availableProcessors());
    }

    public ParallelSearchEngine(CandidateEngine engineTemplate, int numThreads) {
        if (engineTemplate == null) {
            throw new IllegalArgumentException("CandidateEngine template must not be null.");
        }
        if (numThreads <= 0) {
            throw new IllegalArgumentException("numThreads must be positive.");
        }
        this.engineTemplate = engineTemplate;
        this.numThreads = numThreads;
    }

    @Override
    public SearchResult search(long startInclusive, long endExclusive, CancellationToken token) throws Exception {
        if (token == null) {
            throw new IllegalArgumentException("CancellationToken must not be null.");
        }
        if (startInclusive < 0 || endExclusive < startInclusive) {
            throw new IllegalArgumentException("Invalid search range [" + startInclusive + ", " + endExclusive + ")");
        }
        if (startInclusive == endExclusive || token.isCancelled()) {
            return SearchResult.notFound();
        }

        ParallelCore.Result result = ParallelCore.search(
                engineTemplate,
                startInclusive,
                endExclusive,
                numThreads,
                token::isCancelled
        );

        if (result.found != null) {
            return SearchResult.found(result.found);
        }
        return SearchResult.notFound();
    }
}