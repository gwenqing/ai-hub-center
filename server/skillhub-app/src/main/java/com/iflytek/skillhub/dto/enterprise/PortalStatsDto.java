package com.iflytek.skillhub.dto.enterprise;

/**
 * 门户首页概览指标。全部为实时统计，不使用占位数据。
 */
public record PortalStatsDto(
        long skillCount,
        long publishedVersionCount,
        long downloadCount,
        long installCount,
        long contributorCount,
        long namespaceCount,
        long categoryItemCount
) {
}
