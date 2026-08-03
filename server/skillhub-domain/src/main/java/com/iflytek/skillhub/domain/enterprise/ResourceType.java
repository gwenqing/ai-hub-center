package com.iflytek.skillhub.domain.enterprise;

/**
 * 能力市场中的资源类型。
 *
 * <p>一期只有 {@link #SKILL} 有实际数据，{@link #MCP} 与 {@link #PLUGIN} 在二三期启用。
 * 资源相关 ACL 和统计表以此字段区分资源，避免二三期重复建表。
 */
public enum ResourceType {
    SKILL,
    MCP,
    PLUGIN
}
