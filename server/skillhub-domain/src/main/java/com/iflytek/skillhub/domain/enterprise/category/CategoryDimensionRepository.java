package com.iflytek.skillhub.domain.enterprise.category;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository for category dimensions.
 */
public interface CategoryDimensionRepository {
    Optional<CategoryDimension> findById(Long id);
    Optional<CategoryDimension> findBySlug(String slug);
    List<CategoryDimension> findByEnabledTrueOrderBySortOrderAscIdAsc();
    long count();
    CategoryDimension save(CategoryDimension dimension);
}
