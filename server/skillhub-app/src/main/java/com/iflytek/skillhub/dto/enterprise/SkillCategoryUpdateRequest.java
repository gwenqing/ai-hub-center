package com.iflytek.skillhub.dto.enterprise;

import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 全量替换某个 Skill 的分类关联。
 *
 * <p>传入空列表表示清空全部分类。每个元素为 {@code category_item.slug}，
 * 例如 {@code backend-dev} / {@code code-review} / {@code java}。
 */
public record SkillCategoryUpdateRequest(
        @Size(max = 20)
        List<String> categoryItemSlugs
) {
    public List<String> safeSlugs() {
        return categoryItemSlugs != null ? categoryItemSlugs : List.of();
    }
}
