package com.iflytek.skillhub.infra.jpa;

import com.iflytek.skillhub.domain.enterprise.category.CategoryItem;
import com.iflytek.skillhub.domain.enterprise.category.CategoryItemRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryItemJpaRepository
        extends JpaRepository<CategoryItem, Long>, CategoryItemRepository {

    List<CategoryItem> findByDimensionIdAndEnabledTrueOrderBySortOrderAscIdAsc(Long dimensionId);

    List<CategoryItem> findByEnabledTrue();

    List<CategoryItem> findByIdIn(List<Long> ids);

    Optional<CategoryItem> findBySlugAndEnabledTrue(String slug);

    long countByDimensionId(Long dimensionId);
}
