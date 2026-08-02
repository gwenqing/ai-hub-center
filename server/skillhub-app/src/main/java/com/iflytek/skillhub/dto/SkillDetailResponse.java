package com.iflytek.skillhub.dto;

import com.iflytek.skillhub.dto.enterprise.SkillCategoryItemDto;
import java.math.BigDecimal;
import java.util.List;

public record SkillDetailResponse(
        Long id,
        String slug,
        String displayName,
        String ownerId,
        String ownerDisplayName,
        String summary,
        String visibility,
        String status,
        Long downloadCount,
        Long installCount,
        Long callCount,
        Integer starCount,
        Integer subscriptionCount,
        BigDecimal ratingAvg,
        Integer ratingCount,
        boolean hidden,
        String namespace,
        List<SkillLabelDto> labels,
        List<SkillCategoryItemDto> categories,
        boolean canManageLifecycle,
        boolean canSubmitPromotion,
        boolean canInteract,
        boolean canReport,
        SkillLifecycleVersionResponse headlineVersion,
        SkillLifecycleVersionResponse publishedVersion,
        SkillLifecycleVersionResponse ownerPreviewVersion,
        String ownerPreviewReviewComment,
        String resolutionMode
) {}

