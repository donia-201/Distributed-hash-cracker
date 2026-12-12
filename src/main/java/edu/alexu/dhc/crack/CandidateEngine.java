package edu.alexu.dhc.crack;

/**
 * Internal contract between the parallel/benchmark engine and candidate generation/hashing.
 * Each worker thread must obtain its own instance via newInstance() so cryptographic state
 * (such as MessageDigest) is never shared across threads.
 */
public interface CandidateEngine {

    /** Converts a numeric index into its candidate string representation. */
    String indexToCandidate(long index);

    /** Hashes the candidate and returns true if it matches the target digest. */
    boolean matches(String candidate);

    /** Returns a fresh thread-local instance with its own hashing state. */
    CandidateEngine newInstance();
}