package dev.bartolumiu.bakacraft.helpers;

import java.util.List;

/**
 * Detailed series information returned by MangaBaka /series/:id endpoint.
 */
public record SeriesDetail(
        String id,
        String type,
        String title,
        String romanized_title,
        String native_title,
        String description,
        Integer year,
        String status,
        Double rating,
        List<String> authors,
        List<String> links,
        String coverX250
) {}
