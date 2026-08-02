package com.iflytek.skillhub.service;

import com.iflytek.skillhub.domain.enterprise.category.CategoryDimensionRepository;
import com.iflytek.skillhub.domain.enterprise.category.CategoryItemRepository;
import com.iflytek.skillhub.dto.enterprise.CategoryDimensionDto;
import com.iflytek.skillhub.dto.enterprise.CategoryItemDto;
import com.iflytek.skillhub.dto.enterprise.PortalStatsDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 企业门户公开数据服务：分类维度/分类项列表和首页统计指标。
 *
 * <p>统计指标通过 JDBC 直接聚合查询，避免为每个计数单独引入方法。
 * 结果来自实时数据，不使用硬编码占位数字。
 */
@Service
public class EnterprisePortalService {

    private final CategoryDimensionRepository dimensionRepo;
    private final CategoryItemRepository itemRepo;
    private final JdbcTemplate jdbc;

    public EnterprisePortalService(CategoryDimensionRepository dimensionRepo,
                                   CategoryItemRepository itemRepo,
                                   JdbcTemplate jdbc) {
        this.dimensionRepo = dimensionRepo;
        this.itemRepo = itemRepo;
        this.jdbc = jdbc;
    }

    /** 返回所有启用的分类维度及其分类项，附带每项的 Skill 计数。 */
    public List<CategoryDimensionDto> listCategoryDimensions() {
        return dimensionRepo.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(dim -> {
                    var items = itemRepo
                            .findByDimensionIdAndEnabledTrueOrderBySortOrderAscIdAsc(dim.getId())
                            .stream()
                            .map(item -> {
                                long count = countSkillsForCategoryItem(item.getId());
                                return new CategoryItemDto(
                                        item.getSlug(),
                                        item.getDisplayName(),
                                        item.getIcon(),
                                        count);
                            })
                            .toList();
                    return new CategoryDimensionDto(
                            dim.getSlug(),
                            dim.getDisplayName(),
                            dim.isMultiValue(),
                            items);
                })
                .toList();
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
        long categoryItemCount = queryLong(
                "SELECT count(*) FROM category_item WHERE enabled = true");

        return new PortalStatsDto(
                skillCount, publishedVersionCount, downloadCount,
                installCount, contributorCount, namespaceCount, categoryItemCount);
    }

    private long countSkillsForCategoryItem(Long categoryItemId) {
        String sql = """
                SELECT count(*)
                FROM skill s
                JOIN skill_category sc ON sc.skill_id = s.id
                WHERE sc.category_item_id = ?
                  AND s.status = 'ACTIVE'
                  AND s.hidden = false
                """;
        Long result = jdbc.queryForObject(sql, Long.class, categoryItemId);
        return result != null ? result : 0L;
    }

    private long queryLong(String sql) {
        Long result = jdbc.queryForObject(sql, Long.class);
        return result != null ? result : 0L;
    }
}
