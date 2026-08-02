package com.iflytek.skillhub.domain.enterprise.category;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository for category items.
 */
public interface CategoryItemRepository {
    Optional<CategoryItem> findById(Long id);
    List<CategoryItem> findByIdIn(List<Long> ids);
    List<CategoryItem> findByDimensionIdAndEnabledTrueOrderBySortOrderAscIdAsc(Long dimensionId);
    List<CategoryItem> findByEnabledTrue();
    long countByDimensionId(Long dimensionId);
    Optional<CategoryItem> findBySlugAndEnabledTrue(String slug);
    CategoryItem save(CategoryItem item);
}
