package com.iflytek.skillhub.search;

import java.util.List;

/**
 * Immutable search request model shared between application code and search implementations.
 *
 * <p>{@code labelSlugs} filters on the label system (capability markers).
 * {@code categoryItemSlugs} filters on the multi-dimensional category system
 * (role / SDLC stage / tech stack). Both are AND-combined.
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
        boolean requireInstallableLatest,
        List<String> categoryItemSlugs
) {
    public SearchQuery(
            String keyword,
            Long namespaceId,
            SearchVisibilityScope visibilityScope,
            String sortBy,
            int page,
            int size,
            List<String> labelSlugs,
            boolean requireInstallableLatest) {
        this(keyword, namespaceId, visibilityScope, sortBy, page, size,
                labelSlugs, requireInstallableLatest, List.of());
    }

    public SearchQuery(
            String keyword,
            Long namespaceId,
            SearchVisibilityScope visibilityScope,
            String sortBy,
            int page,
            int size,
            List<String> labelSlugs) {
        this(keyword, namespaceId, visibilityScope, sortBy, page, size, labelSlugs, false, List.of());
    }

    public SearchQuery(
            String keyword,
            Long namespaceId,
            SearchVisibilityScope visibilityScope,
            String sortBy,
            int page,
            int size) {
        this(keyword, namespaceId, visibilityScope, sortBy, page, size, List.of(), false, List.of());
    }
}
