package com.iflytek.skillhub.infra.jpa;

import com.iflytek.skillhub.domain.enterprise.category.SkillCategory;
import com.iflytek.skillhub.domain.enterprise.category.SkillCategoryRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface SkillCategoryJpaRepository
        extends JpaRepository<SkillCategory, Long>, SkillCategoryRepository {

    List<SkillCategory> findBySkillId(Long skillId);

    List<SkillCategory> findBySkillIdIn(List<Long> skillIds);

    Optional<SkillCategory> findBySkillIdAndCategoryItemId(Long skillId, Long categoryItemId);

    long countBySkillId(Long skillId);

    @Override
    @Modifying
    @Transactional
    @Query("DELETE FROM SkillCategory sc WHERE sc.skillId = :skillId")
    void deleteBySkillId(@Param("skillId") Long skillId);
}
