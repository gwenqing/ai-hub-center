package com.iflytek.skillhub.auth.feishu;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.iflytek.skillhub.auth.exception.AuthFlowException;
import com.iflytek.skillhub.auth.oauth.OAuthClaims;
import com.iflytek.skillhub.auth.oauth.OAuthLoginFlowService;
import com.iflytek.skillhub.auth.rbac.PlatformPrincipal;
import com.iflytek.skillhub.auth.session.PlatformSessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FeishuLoginServiceTest {

    private FeishuClient client;
    private FeishuClaimsExtractor extractor;
    private OAuthLoginFlowService oauthLoginFlowService;
    private PlatformSessionService sessionService;
    private FeishuLoginService service;
    private HttpServletRequest request;
    private HttpSession session;

    @BeforeEach
    void setUp() {
        client = mock(FeishuClient.class);
        extractor = mock(FeishuClaimsExtractor.class);
        oauthLoginFlowService = mock(OAuthLoginFlowService.class);
        sessionService = mock(PlatformSessionService.class);
        service = new FeishuLoginService(client, extractor, oauthLoginFlowService, sessionService);
        request = mock(HttpServletRequest.class);
        session = mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(session);
    }

    @Test
    void rejectsMismatchedStateBeforeCallingFeishu() {
        when(session.getAttribute(FeishuLoginService.SESSION_STATE_ATTRIBUTE)).thenReturn("expected");

        assertThatThrownBy(() -> service.login("code", "wrong", request))
                .isInstanceOf(AuthFlowException.class)
                .hasMessage("error.auth.feishu.invalidState");
        verify(client, never()).getUserAccessToken(any());
        verify(session).removeAttribute(FeishuLoginService.SESSION_STATE_ATTRIBUTE);
    }

    @Test
    void authenticatesAndEstablishesSessionForValidState() {
        var userInfo = new FeishuClient.FeishuUserInfo(
                "张三", null, null, "ou_1", "on_1", null, null, null, null);
        var claims = new OAuthClaims("feishu", "on_1", "on_1@inovance.com", false,
                "张三", Map.of());
        var principal = new PlatformPrincipal(
                "usr_1", "张三", claims.email(), null, "feishu", Set.of("USER"));
        when(session.getAttribute(FeishuLoginService.SESSION_STATE_ATTRIBUTE)).thenReturn("state");
        when(client.getUserAccessToken("code")).thenReturn("token");
        when(client.getUserInfo("token")).thenReturn(userInfo);
        when(extractor.extract(userInfo)).thenReturn(claims);
        when(oauthLoginFlowService.authenticate(claims)).thenReturn(principal);

        service.login("code", "state", request);

        verify(session).removeAttribute(FeishuLoginService.SESSION_STATE_ATTRIBUTE);
        verify(sessionService).establishSession(principal, request);
    }
}
