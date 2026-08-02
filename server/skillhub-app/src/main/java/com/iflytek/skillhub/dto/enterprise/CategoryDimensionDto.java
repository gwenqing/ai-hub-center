package com.iflytek.skillhub.dto.enterprise;

import java.util.List;

/**
 * 一个分类维度及其下属分类项，用于门户筛选栏。
 */
public record CategoryDimensionDto(
        String slug,
        String displayName,
        boolean multiValue,
        List<CategoryItemDto> items
) {
}
