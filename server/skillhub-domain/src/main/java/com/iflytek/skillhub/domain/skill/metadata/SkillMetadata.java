package com.iflytek.skillhub.domain.skill.metadata;

import java.util.List;
import java.util.Map;

/**
 * SKILL.md 解析结果。
 *
 * <p>{@code examples} 来自 frontmatter 的 {@code examples} 或 {@code x-astron-examples} 键，
 * 缺失时为空列表，不影响发布。
 */
public record SkillMetadata(
    String name,
    String description,
    String version,
    String body,
    Map<String, Object> frontmatter,
    List<SkillExample> examples
) {
    /** 兼容既有调用点：不带 examples 的构造视为无示例。 */
    public SkillMetadata(
            String name,
            String description,
            String version,
            String body,
            Map<String, Object> frontmatter) {
        this(name, description, version, body, frontmatter, List.of());
    }
}

