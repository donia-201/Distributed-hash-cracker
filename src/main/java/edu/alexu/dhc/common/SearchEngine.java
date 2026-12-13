package edu.alexu.dhc.common;

public interface SearchEngine {

    SearchResult search(long startInclusive, long endExclusive, CancellationToken token) throws Exception;
    
}