package com.iflytek.skillhub.domain.enterprise.category;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository for skill-to-category associations.
 */
public interface SkillCategoryRepository {
    List<SkillCategory> findBySkillId(Long skillId);

    List<SkillCategory> findBySkillIdIn(List<Long> skillIds);

    Optional<SkillCategory> findBySkillIdAndCategoryItemId(Long skillId, Long categoryItemId);

    long countBySkillId(Long skillId);

    SkillCategory save(SkillCategory skillCategory);

    void delete(SkillCategory skillCategory);

    /** 清除某个 Skill 的全部分类关联，用于 skill 删除时清理。 */
    void deleteBySkillId(Long skillId);
}
