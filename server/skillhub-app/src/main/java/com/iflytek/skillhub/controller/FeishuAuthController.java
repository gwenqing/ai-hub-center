package com.iflytek.skillhub.controller;

import com.iflytek.skillhub.auth.feishu.FeishuLoginService;
import com.iflytek.skillhub.auth.feishu.FeishuProperties;
import com.iflytek.skillhub.auth.rbac.PlatformPrincipal;
import com.iflytek.skillhub.dto.ApiResponse;
import com.iflytek.skillhub.dto.ApiResponseFactory;
import com.iflytek.skillhub.dto.AuthMeResponse;
import com.iflytek.skillhub.dto.FeishuLoginRequest;
import com.iflytek.skillhub.dto.FeishuQrConfigResponse;
import com.iflytek.skillhub.ratelimit.RateLimit;
import com.iflytek.skillhub.service.AuthMeResponseAssembler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Transport endpoints for Feishu QR login. */
@RestController
@RequestMapping("/api/v1/auth/feishu")
@ConditionalOnProperty(prefix = "skillhub.feishu", name = "enabled", havingValue = "true")
public class FeishuAuthController extends BaseApiController {

    private final FeishuProperties properties;
    private final FeishuLoginService loginService;
    private final AuthMeResponseAssembler responseAssembler;

    public FeishuAuthController(ApiResponseFactory responseFactory,
                                FeishuProperties properties,
                                FeishuLoginService loginService,
                                AuthMeResponseAssembler responseAssembler) {
        super(responseFactory);
        this.properties = properties;
        this.loginService = loginService;
        this.responseAssembler = responseAssembler;
    }

    @GetMapping("/qr-config")
    public ApiResponse<FeishuQrConfigResponse> qrConfig(HttpServletRequest request) {
        return ok("response.success.read", new FeishuQrConfigResponse(
                properties.getAppId(), properties.getRedirectUri(), loginService.issueState(request)));
    }

    @PostMapping("/login")
    @RateLimit(category = "auth-feishu-login", authenticated = 20, anonymous = 10, windowSeconds = 60)
    public ApiResponse<AuthMeResponse> login(@Valid @RequestBody FeishuLoginRequest request,
                                             HttpServletRequest httpRequest) {
        PlatformPrincipal principal = loginService.login(request.code(), request.state(), httpRequest);
        return ok("response.success.read", responseAssembler.from(principal));
    }
}
