package com.iflytek.skillhub.controller.portal;

import com.iflytek.skillhub.auth.rbac.PlatformPrincipal;
import com.iflytek.skillhub.controller.BaseApiController;
import com.iflytek.skillhub.domain.enterprise.stats.InstallEventService;
import com.iflytek.skillhub.dto.ApiResponse;
import com.iflytek.skillhub.dto.ApiResponseFactory;
import com.iflytek.skillhub.dto.enterprise.InstallEventReportRequest;
import com.iflytek.skillhub.ratelimit.RateLimit;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CLI 安装回执上报端点。
 *
 * <p>下载量由服务端在下载接口直接记账；INSTALL / UPGRADE / UNINSTALL / CALL
 * 需要客户端在本地动作完成后回执上报，服务端无法自行观测。
 *
 * <p>每个事件携带 CLI 生成的 {@code eventId} 做幂等，重复上报静默忽略，
 * 因此 CLI 可以安全重试。
 */
@RestController
@RequestMapping({"/api/v1/skills", "/api/web/skills", "/api/cli/v1/skills"})
public class SkillTelemetryController extends BaseApiController {

    private final InstallEventService installEventService;

    public SkillTelemetryController(ApiResponseFactory responseFactory,
                                    InstallEventService installEventService) {
        super(responseFactory);
        this.installEventService = installEventService;
    }

    /**
     * 上报单个安装事件。返回 {@code true} 表示本次为首次记账，
     * {@code false} 表示 eventId 已存在（幂等命中，未重复计数）。
     */
    @PostMapping("/{skillId}/telemetry")
    @RateLimit(category = "telemetry", authenticated = 120, anonymous = 0)
    public ApiResponse<Boolean> reportEvent(
            @PathVariable Long skillId,
            @Valid @RequestBody InstallEventReportRequest request,
            @AuthenticationPrincipal PlatformPrincipal principal) {

        boolean recorded = installEventService.record(
                new InstallEventService.InstallEventRecord(
                        request.eventId(),
                        request.toEventType(),
                        skillId,
                        request.versionId(),
                        request.client(),
                        request.normalizedScope(),
                        request.cliVersion(),
                        principal != null ? principal.userId() : null));

        return ok("response.success.created", recorded);
    }
}
