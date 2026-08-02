package com.iflytek.skillhub.dto.enterprise;

/**
 * 单个分类项。{@code skillCount} 为该分类项下已发布且当前调用方可见的 Skill 数量。
 */
public record CategoryItemDto(
        String slug,
        String displayName,
        String icon,
        long skillCount
) {
}
