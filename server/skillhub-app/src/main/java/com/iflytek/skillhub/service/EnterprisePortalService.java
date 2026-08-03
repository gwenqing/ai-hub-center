package com.iflytek.skillhub.service;

import com.iflytek.skillhub.dto.enterprise.PortalStatsDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 企业门户公开统计服务。
 *
 * <p>统计指标通过 JDBC 直接聚合查询，避免为每个计数单独引入方法。
 * 结果来自实时数据，不使用硬编码占位数字。
 */
@Service
public class EnterprisePortalService {

    private final JdbcTemplate jdbc;

    public EnterprisePortalService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 返回门户首页概览指标（全部从数据库实时统计）。 */
    public PortalStatsDto getPortalStats() {
        long skillCount = queryLong(
                "SELECT count(*) FROM skill WHERE status = 'ACTIVE' AND hidden = false");
        long publishedVersionCount = queryLong(
                "SELECT count(*) FROM skill_version WHERE status = 'PUBLISHED'");
        long downloadCount = queryLong(
                "SELECT coalesce(sum(download_count), 0) FROM skill");
        long installCount = queryLong(
                "SELECT count(*) FROM install_event WHERE event_type = 'INSTALL'");
        long contributorCount = queryLong(
                "SELECT count(distinct owner_id) FROM skill WHERE status = 'ACTIVE'");
        long namespaceCount = queryLong(
                "SELECT count(*) FROM namespace WHERE status <> 'ARCHIVED'");
        return new PortalStatsDto(
                skillCount, publishedVersionCount, downloadCount,
                installCount, contributorCount, namespaceCount);
    }

    private long queryLong(String sql) {
        Long result = jdbc.queryForObject(sql, Long.class);
        return result != null ? result : 0L;
    }
}
