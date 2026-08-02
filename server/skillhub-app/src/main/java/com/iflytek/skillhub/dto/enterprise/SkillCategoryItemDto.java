package com.iflytek.skillhub.dto.enterprise;

/**
 * 挂在某个 Skill 上的分类项，带所属维度信息，便于前端按维度分组展示。
 */
public record SkillCategoryItemDto(
        String dimensionSlug,
        String dimensionDisplayName,
        String slug,
        String displayName,
        String icon
) {
}
