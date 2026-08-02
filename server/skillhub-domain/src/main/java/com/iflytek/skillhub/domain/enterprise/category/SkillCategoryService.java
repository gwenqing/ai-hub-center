package com.iflytek.skillhub.domain.enterprise.category;

import com.iflytek.skillhub.domain.shared.exception.DomainBadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 维护 Skill 与分类项的关联。
 *
 * <p>规则：
 * <ul>
 *   <li>维度声明 {@code multiValue=false} 时，同一维度下只能保留一个分类项，重复设置会替换旧值</li>
 *   <li>单个 Skill 关联的分类项总数上限 {@value #MAX_CATEGORIES_PER_SKILL}</li>
 *   <li>只接受启用状态的分类项，避免把已下线的分类挂到新 Skill 上</li>
 * </ul>
 *
 * <p>权限判定不在本服务内完成，由应用层结合 skill owner / namespace 角色决定。
 */
@Service
public class SkillCategoryService {

    /** 单个 Skill 最多关联的分类项数量。 */
    public static final int MAX_CATEGORIES_PER_SKILL = 20;

    private final SkillCategoryRepository skillCategoryRepository;
    private final CategoryItemRepository categoryItemRepository;
    private final CategoryDimensionRepository categoryDimensionRepository;

    public SkillCategoryService(SkillCategoryRepository skillCategoryRepository,
                                CategoryItemRepository categoryItemRepository,
                                CategoryDimensionRepository categoryDimensionRepository) {
        this.skillCategoryRepository = skillCategoryRepository;
        this.categoryItemRepository = categoryItemRepository;
        this.categoryDimensionRepository = categoryDimensionRepository;
    }

    /** 读取某个 Skill 已关联的分类项（按维度顺序、分类项顺序）。 */
    public List<CategoryItem> listCategoryItems(Long skillId) {
        List<Long> itemIds = skillCategoryRepository.findBySkillId(skillId).stream()
                .map(SkillCategory::getCategoryItemId)
                .toList();
        if (itemIds.isEmpty()) {
            return List.of();
        }
        return categoryItemRepository.findByIdIn(itemIds).stream()
                .sorted((left, right) -> {
                    int byDimension = Long.compare(left.getDimensionId(), right.getDimensionId());
                    if (byDimension != 0) {
                        return byDimension;
                    }
                    int bySort = Integer.compare(left.getSortOrder(), right.getSortOrder());
                    return bySort != 0 ? bySort : Long.compare(left.getId(), right.getId());
                })
                .toList();
    }

    /** 批量读取多个 Skill 的分类项，用于列表页避免 N+1。 */
    public Map<Long, List<CategoryItem>> listCategoryItemsBySkillIds(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return Map.of();
        }
        List<SkillCategory> links = skillCategoryRepository.findBySkillIdIn(skillIds);
        if (links.isEmpty()) {
            return Map.of();
        }
        List<Long> itemIds = links.stream().map(SkillCategory::getCategoryItemId).distinct().toList();
        Map<Long, CategoryItem> itemsById = new LinkedHashMap<>();
        for (CategoryItem item : categoryItemRepository.findByIdIn(itemIds)) {
            itemsById.put(item.getId(), item);
        }
        Map<Long, List<CategoryItem>> result = new LinkedHashMap<>();
        for (SkillCategory link : links) {
            CategoryItem item = itemsById.get(link.getCategoryItemId());
            if (item != null) {
                result.computeIfAbsent(link.getSkillId(), key -> new ArrayList<>()).add(item);
            }
        }
        return result;
    }

    /**
     * 全量替换某个 Skill 的分类项关联。
     *
     * <p>传入空列表表示清空全部分类。
     */
    @Transactional
    public void replaceCategories(Long skillId, List<String> categoryItemSlugs, String actorUserId) {
        List<String> requested = categoryItemSlugs == null ? List.of() : categoryItemSlugs.stream()
                .filter(slug -> slug != null && !slug.isBlank())
                .map(String::trim)
                .distinct()
                .toList();

        if (requested.size() > MAX_CATEGORIES_PER_SKILL) {
            throw new DomainBadRequestException(
                    "error.skillCategory.tooMany", String.valueOf(MAX_CATEGORIES_PER_SKILL));
        }

        List<CategoryItem> resolved = resolveItems(requested);
        enforceSingleValueDimensions(resolved);

        List<SkillCategory> existing = skillCategoryRepository.findBySkillId(skillId);
        List<Long> targetItemIds = resolved.stream().map(CategoryItem::getId).toList();

        for (SkillCategory link : existing) {
            if (!targetItemIds.contains(link.getCategoryItemId())) {
                skillCategoryRepository.delete(link);
            }
        }

        List<Long> existingItemIds = existing.stream().map(SkillCategory::getCategoryItemId).toList();
        for (Long itemId : targetItemIds) {
            if (!existingItemIds.contains(itemId)) {
                skillCategoryRepository.save(new SkillCategory(skillId, itemId, actorUserId));
            }
        }
    }

    /** 删除某个 Skill 的全部分类关联，用于 skill 删除时清理。 */
    @Transactional
    public void clearCategories(Long skillId) {
        skillCategoryRepository.deleteBySkillId(skillId);
    }

    private List<CategoryItem> resolveItems(List<String> slugs) {
        List<CategoryItem> resolved = new ArrayList<>();
        for (String slug : slugs) {
            Optional<CategoryItem> item = categoryItemRepository.findBySlugAndEnabledTrue(slug);
            if (item.isEmpty()) {
                throw new DomainBadRequestException("error.skillCategory.item.notFound", slug);
            }
            resolved.add(item.get());
        }
        return resolved;
    }

    /** 对 {@code multiValue=false} 的维度，拒绝一次提交里出现同维度多个分类项。 */
    private void enforceSingleValueDimensions(List<CategoryItem> items) {
        Map<Long, String> seenByDimension = new LinkedHashMap<>();
        for (CategoryItem item : items) {
            Optional<CategoryDimension> dimension = categoryDimensionRepository.findById(item.getDimensionId());
            if (dimension.isEmpty() || dimension.get().isMultiValue()) {
                continue;
            }
            String previous = seenByDimension.put(item.getDimensionId(), item.getSlug());
            if (previous != null) {
                throw new DomainBadRequestException(
                        "error.skillCategory.dimension.singleValue", dimension.get().getSlug());
            }
        }
    }
}
