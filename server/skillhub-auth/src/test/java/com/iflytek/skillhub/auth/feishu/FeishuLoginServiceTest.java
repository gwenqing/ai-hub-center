package com.iflytek.skillhub.auth.feishu;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.argThat;

import com.iflytek.skillhub.auth.exception.AuthFlowException;
import com.iflytek.skillhub.auth.oauth.OAuthClaims;
import com.iflytek.skillhub.auth.oauth.OAuthLoginFlowService;
import com.iflytek.skillhub.auth.rbac.PlatformPrincipal;
import com.iflytek.skillhub.auth.session.PlatformSessionService;
import com.iflytek.skillhub.domain.user.UserAccount;
import com.iflytek.skillhub.domain.user.UserAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FeishuLoginServiceTest {

    private FeishuClient client;
    private FeishuClaimsExtractor extractor;
    private OAuthLoginFlowService oauthLoginFlowService;
    private PlatformSessionService sessionService;
    private FeishuOrganizationDirectory organizationDirectory;
    private UserAccountRepository userAccountRepository;
    private FeishuLoginService service;
    private HttpServletRequest request;
    private HttpSession session;

    @BeforeEach
    void setUp() {
        client = mock(FeishuClient.class);
        extractor = mock(FeishuClaimsExtractor.class);
        oauthLoginFlowService = mock(OAuthLoginFlowService.class);
        sessionService = mock(PlatformSessionService.class);
        organizationDirectory = mock(FeishuOrganizationDirectory.class);
        userAccountRepository = mock(UserAccountRepository.class);
        service = new FeishuLoginService(client, extractor, oauthLoginFlowService, sessionService,
                organizationDirectory, userAccountRepository);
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
        UserAccount user = new UserAccount("usr_1", "张三", claims.email(), null);
        when(userAccountRepository.findById("usr_1")).thenReturn(Optional.of(user));
        when(organizationDirectory.findActiveUser(java.util.List.of("ou_1", "on_1")))
                .thenReturn(Optional.of(new FeishuOrganizationDirectory.HrUser(
                        "ou_1", "dept-1", "root/dept-1", "平台部")));

        service.login("code", "state", request);

        verify(session).removeAttribute(FeishuLoginService.SESSION_STATE_ATTRIBUTE);
        verify(userAccountRepository).save(user);
        org.assertj.core.api.Assertions.assertThat(user.getDeptId()).isEqualTo("dept-1");
        org.assertj.core.api.Assertions.assertThat(user.getDeptLvlAllId()).isEqualTo("root/dept-1");
        org.assertj.core.api.Assertions.assertThat(user.getDeptName()).isEqualTo("平台部");
        verify(sessionService).establishSession(argThat(sessionPrincipal ->
                "usr_1".equals(sessionPrincipal.userId())
                        && "dept-1".equals(sessionPrincipal.deptId())
                        && "root/dept-1".equals(sessionPrincipal.deptLvlAllId())),
                org.mockito.ArgumentMatchers.same(request));
    }
}
