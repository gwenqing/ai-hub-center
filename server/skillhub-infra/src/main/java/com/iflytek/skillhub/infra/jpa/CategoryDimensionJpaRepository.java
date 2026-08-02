package com.iflytek.skillhub.infra.jpa;

import com.iflytek.skillhub.domain.enterprise.category.CategoryDimension;
import com.iflytek.skillhub.domain.enterprise.category.CategoryDimensionRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryDimensionJpaRepository
        extends JpaRepository<CategoryDimension, Long>, CategoryDimensionRepository {

    Optional<CategoryDimension> findBySlug(String slug);

    List<CategoryDimension> findByEnabledTrueOrderBySortOrderAscIdAsc();
}
