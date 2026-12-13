package edu.alexu.dhc.common;

public record SearchResult(boolean found, String password) {

    public static SearchResult notFound() {
        return new SearchResult(false, null);
    }

    public static SearchResult found(String password) {
        return new SearchResult(true, password);
    }
    
}