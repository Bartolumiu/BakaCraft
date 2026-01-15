package dev.bartolumiu.bakacraft.helpers;

/**
 * Simple immutable container for search results returned by the MangaBaka API.
 */
public record SearchResult(
        String id,
        String type,
        String title,
        String romanized_title,
        String native_title
) {}
