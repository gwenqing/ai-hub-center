package com.iflytek.skillhub.service;

import com.iflytek.skillhub.domain.enterprise.category.CategoryDimension;
import com.iflytek.skillhub.domain.enterprise.category.CategoryDimensionRepository;
import com.iflytek.skillhub.domain.enterprise.category.CategoryItem;
import com.iflytek.skillhub.domain.enterprise.category.SkillCategoryService;
import com.iflytek.skillhub.domain.namespace.Namespace;
import com.iflytek.skillhub.domain.namespace.NamespaceRepository;
import com.iflytek.skillhub.domain.namespace.NamespaceRole;
import com.iflytek.skillhub.domain.shared.exception.DomainBadRequestException;
import com.iflytek.skillhub.domain.shared.exception.DomainForbiddenException;
import com.iflytek.skillhub.domain.skill.Skill;
import com.iflytek.skillhub.domain.skill.service.SkillSlugResolutionService;
import com.iflytek.skillhub.dto.enterprise.SkillCategoryItemDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 应用层服务：管理 Skill 的多维分类关联。
 *
 * <p>权限规则：skill owner 或 namespace ADMIN/OWNER 可修改；其余角色只读。
 */
@Service
public class SkillCategoryAppService {

    private final SkillCategoryService skillCategoryService;
    private final CategoryDimensionRepository dimensionRepository;
    private final SkillSlugResolutionService skillSlugResolutionService;
    private final NamespaceRepository namespaceRepository;

    public SkillCategoryAppService(SkillCategoryService skillCategoryService,
                                   CategoryDimensionRepository dimensionRepository,
                                   SkillSlugResolutionService skillSlugResolutionService,
                                   NamespaceRepository namespaceRepository) {
        this.skillCategoryService = skillCategoryService;
        this.dimensionRepository = dimensionRepository;
        this.skillSlugResolutionService = skillSlugResolutionService;
        this.namespaceRepository = namespaceRepository;
    }

    /** 读取某个 Skill 已关联的分类项（带维度信息），直接通过 skillId 调用，供详情接口用。 */
    public List<SkillCategoryItemDto> listCategoriesBySkillId(Long skillId) {
        return toDtos(skillCategoryService.listCategoryItems(skillId));
    }

    /** 读取某个 Skill 已关联的分类项，通过 namespace+slug 寻址，供分类子接口用。 */
    public List<SkillCategoryItemDto> listCategories(String namespaceSlug, String skillSlug,
                                                      String userId, Map<Long, NamespaceRole> userNsRoles) {
        Namespace namespace = namespaceRepository.findBySlug(namespaceSlug)
                .orElseThrow(() -> new DomainBadRequestException("error.namespace.slug.notFound", namespaceSlug));
        Skill skill = skillSlugResolutionService.resolve(
                namespace.getId(), skillSlug, userId,
                SkillSlugResolutionService.Preference.CURRENT_USER);
        return toDtos(skillCategoryService.listCategoryItems(skill.getId()));
    }

    /** 全量替换某个 Skill 的分类关联，通过 namespace+slug 寻址。 */
    @Transactional
    public List<SkillCategoryItemDto> replaceCategories(
            String namespaceSlug,
            String skillSlug,
            List<String> categoryItemSlugs,
            String userId,
            Map<Long, NamespaceRole> userNsRoles) {

        Skill skill = resolveSkillWithWritePermission(namespaceSlug, skillSlug, userId, userNsRoles);
        skillCategoryService.replaceCategories(skill.getId(), categoryItemSlugs, userId);
        return toDtos(skillCategoryService.listCategoryItems(skill.getId()));
    }

    private List<SkillCategoryItemDto> toDtos(List<CategoryItem> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        return items.stream()
                .map(item -> {
                    Optional<CategoryDimension> dimension = dimensionRepository.findById(item.getDimensionId());
                    String dimSlug = dimension.map(CategoryDimension::getSlug).orElse("");
                    String dimName = dimension.map(CategoryDimension::getDisplayName).orElse("");
                    return new SkillCategoryItemDto(
                            dimSlug, dimName,
                            item.getSlug(), item.getDisplayName(), item.getIcon());
                })
                .toList();
    }

    private Skill resolveSkillWithWritePermission(String namespaceSlug,
                                                   String skillSlug,
                                                   String userId,
                                                   Map<Long, NamespaceRole> userNsRoles) {
        Namespace namespace = namespaceRepository.findBySlug(namespaceSlug)
                .orElseThrow(() -> new DomainBadRequestException("error.namespace.slug.notFound", namespaceSlug));
        Skill skill = skillSlugResolutionService.resolve(
                namespace.getId(), skillSlug, userId,
                SkillSlugResolutionService.Preference.CURRENT_USER);

        Map<Long, NamespaceRole> roles = userNsRoles != null ? userNsRoles : Map.of();
        NamespaceRole nsRole = roles.get(namespace.getId());
        boolean isOwner = userId != null && userId.equals(skill.getOwnerId());
        boolean isNsAdmin = nsRole == NamespaceRole.ADMIN || nsRole == NamespaceRole.OWNER;

        if (!isOwner && !isNsAdmin) {
            throw new DomainForbiddenException("error.skill.category.edit.denied");
        }
        return skill;
    }
}
