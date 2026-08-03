package com.iflytek.skillhub.search;

import java.util.List;

/**
 * Immutable search request model shared between application code and search implementations.
 *
 * <p>{@code labelSlugs} filters on the label system (capability markers).
 * <p>Supported {@code sortBy} values: {@code newest}, {@code downloads}, {@code rating},
 * {@code installs}, {@code calls}, {@code relevance} (default when keyword present).
 */
public record SearchQuery(
        String keyword,
        Long namespaceId,
        SearchVisibilityScope visibilityScope,
        String sortBy,
        int page,
        int size,
        List<String> labelSlugs,
        boolean requireInstallableLatest
) {
    public SearchQuery(
            String keyword,
            Long namespaceId,
            SearchVisibilityScope visibilityScope,
            String sortBy,
            int page,
            int size,
            List<String> labelSlugs) {
        this(keyword, namespaceId, visibilityScope, sortBy, page, size, labelSlugs, false);
    }

    public SearchQuery(
            String keyword,
            Long namespaceId,
            SearchVisibilityScope visibilityScope,
            String sortBy,
            int page,
            int size) {
        this(keyword, namespaceId, visibilityScope, sortBy, page, size, List.of(), false);
    }
}
