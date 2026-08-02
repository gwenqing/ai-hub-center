package com.iflytek.skillhub.controller.portal;

import com.iflytek.skillhub.controller.BaseApiController;
import com.iflytek.skillhub.domain.namespace.NamespaceRole;
import com.iflytek.skillhub.dto.ApiResponse;
import com.iflytek.skillhub.dto.ApiResponseFactory;
import com.iflytek.skillhub.dto.enterprise.SkillCategoryItemDto;
import com.iflytek.skillhub.dto.enterprise.SkillCategoryUpdateRequest;
import com.iflytek.skillhub.service.SkillCategoryAppService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理单个 Skill 的多维分类关联（人员角色 / 软件工程阶段 / 技术栈）。
 *
 * <p>读取无需登录；写入要求 skill owner 或 namespace ADMIN/OWNER。
 * 采用全量替换语义，避免多次单项 attach/detach 造成的中间态。
 */
@RestController
@RequestMapping({
        "/api/v1/skills/{namespace}/{slug}/categories",
        "/api/web/skills/{namespace}/{slug}/categories"
})
public class SkillCategoryController extends BaseApiController {

    private final SkillCategoryAppService skillCategoryAppService;

    public SkillCategoryController(SkillCategoryAppService skillCategoryAppService,
                                   ApiResponseFactory responseFactory) {
        super(responseFactory);
        this.skillCategoryAppService = skillCategoryAppService;
    }

    @GetMapping
    public ApiResponse<List<SkillCategoryItemDto>> listCategories(
            @PathVariable String namespace,
            @PathVariable String slug,
            @RequestAttribute(value = "userId", required = false) String userId,
            @RequestAttribute(value = "userNsRoles", required = false) Map<Long, NamespaceRole> userNsRoles) {
        return ok("response.success.read",
                skillCategoryAppService.listCategories(
                        namespace, slug, userId, userNsRoles != null ? userNsRoles : Map.of()));
    }

    /** 全量替换分类关联。空列表表示清空。 */
    @PutMapping
    public ApiResponse<List<SkillCategoryItemDto>> replaceCategories(
            @PathVariable String namespace,
            @PathVariable String slug,
            @Valid @RequestBody SkillCategoryUpdateRequest request,
            @RequestAttribute("userId") String userId,
            @RequestAttribute(value = "userNsRoles", required = false) Map<Long, NamespaceRole> userNsRoles) {
        return ok("response.success.updated",
                skillCategoryAppService.replaceCategories(
                        namespace, slug, request.safeSlugs(), userId,
                        userNsRoles != null ? userNsRoles : Map.of()));
    }
}
