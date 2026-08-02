package com.iflytek.skillhub.controller.portal;

import com.iflytek.skillhub.controller.BaseApiController;
import com.iflytek.skillhub.dto.ApiResponse;
import com.iflytek.skillhub.dto.ApiResponseFactory;
import com.iflytek.skillhub.dto.enterprise.CategoryDimensionDto;
import com.iflytek.skillhub.dto.enterprise.PortalStatsDto;
import com.iflytek.skillhub.service.EnterprisePortalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 企业门户公开数据接口。
 *
 * <p>所有端点均无需登录，通过 RouteSecurityPolicyRegistry 中的 PERMIT_ALL 策略开放。
 */
@RestController
@RequestMapping({"/api/v1/enterprise", "/api/web/enterprise"})
public class EnterprisePortalController extends BaseApiController {

    private final EnterprisePortalService portalService;

    public EnterprisePortalController(EnterprisePortalService portalService,
                                      ApiResponseFactory responseFactory) {
        super(responseFactory);
        this.portalService = portalService;
    }

    /**
     * 返回所有启用的分类维度及其分类项列表（含每项 Skill 计数）。
     * 前端用于首页筛选导航栏。
     */
    @GetMapping("/categories")
    public ApiResponse<List<CategoryDimensionDto>> listCategories() {
        return ok("response.success.read", portalService.listCategoryDimensions());
    }

    /**
     * 返回首页概览指标（技能数、版本数、下载量、安装量等）。
     * 所有数据来自实时统计，不使用硬编码占位数字。
     */
    @GetMapping("/stats")
    public ApiResponse<PortalStatsDto> getStats() {
        return ok("response.success.read", portalService.getPortalStats());
    }
}
