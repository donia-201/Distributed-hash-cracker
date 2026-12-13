package edu.alexu.dhc.crack;

import edu.alexu.dhc.common.IndexConverter;
import edu.alexu.dhc.common.SHA256Hasher;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Adapts Person 1's IndexConverter and SHA256Hasher to the thread-local CandidateEngine contract.
 */
public class TeamCandidateEngine implements CandidateEngine {

    private final String charset;
    private final int length;
    private final String targetHashHex;
    private final MessageDigest digest;

    public TeamCandidateEngine(String charset, int length, String targetHashHex) {
        if (charset == null || charset.isEmpty()) {
            throw new IllegalArgumentException("Character set must not be null or empty.");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("Password length must be positive.");
        }
        if (targetHashHex == null || !targetHashHex.matches("(?i)[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Target SHA-256 hash must be a 64-character hex string.");
        }

        this.charset = charset;
        this.length = length;
        this.targetHashHex = targetHashHex.toLowerCase(Locale.ROOT);
        this.digest = SHA256Hasher.createDigest();
    }

    @Override
    public String indexToCandidate(long index) {
        if (index < 0) {
            throw new IllegalArgumentException("Index must be non-negative: " + index);
        }
        return IndexConverter.indexToCandidate(BigInteger.valueOf(index), charset, length);
    }

    @Override
    public boolean matches(String candidate) {
        if (candidate == null) {
            return false;
        }
        String hash = SHA256Hasher.hash(candidate, digest);
        return targetHashHex.equals(hash);
    }

    @Override
    public CandidateEngine newInstance() {
        return new TeamCandidateEngine(charset, length, targetHashHex);
    }
}