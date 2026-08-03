package com.iflytek.skillhub.auth.feishu;

import com.iflytek.skillhub.auth.exception.AuthFlowException;
import com.iflytek.skillhub.auth.oauth.OAuthLoginFlowService;
import com.iflytek.skillhub.auth.oauth.AccountDisabledException;
import com.iflytek.skillhub.auth.oauth.AccountPendingException;
import com.iflytek.skillhub.auth.rbac.PlatformPrincipal;
import com.iflytek.skillhub.auth.session.PlatformSessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.stereotype.Service;

/** Owns Feishu QR state issuance, callback validation, and session establishment. */
@Service
public class FeishuLoginService {

    public static final String SESSION_STATE_ATTRIBUTE = "feishuOAuthState";
    private final SecureRandom secureRandom = new SecureRandom();
    private final FeishuClient feishuClient;
    private final FeishuClaimsExtractor claimsExtractor;
    private final OAuthLoginFlowService oauthLoginFlowService;
    private final PlatformSessionService platformSessionService;

    public FeishuLoginService(FeishuClient feishuClient,
                              FeishuClaimsExtractor claimsExtractor,
                              OAuthLoginFlowService oauthLoginFlowService,
                              PlatformSessionService platformSessionService) {
        this.feishuClient = feishuClient;
        this.claimsExtractor = claimsExtractor;
        this.oauthLoginFlowService = oauthLoginFlowService;
        this.platformSessionService = platformSessionService;
    }

    public String issueState(HttpServletRequest request) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        request.getSession(true).setAttribute(SESSION_STATE_ATTRIBUTE, state);
        return state;
    }

    public PlatformPrincipal login(String code, String state, HttpServletRequest request) {
        validateAndConsumeState(state, request.getSession(false));
        String userAccessToken = feishuClient.getUserAccessToken(code);
        PlatformPrincipal principal;
        try {
            principal = oauthLoginFlowService.authenticate(
                    claimsExtractor.extract(feishuClient.getUserInfo(userAccessToken)));
        } catch (AccountPendingException ex) {
            throw new AuthFlowException(HttpStatus.FORBIDDEN, "error.auth.local.accountPending");
        } catch (AccountDisabledException ex) {
            throw new AuthFlowException(HttpStatus.FORBIDDEN, "error.auth.local.accountDisabled");
        } catch (OAuth2AuthenticationException ex) {
            throw new AuthFlowException(HttpStatus.FORBIDDEN, "error.auth.feishu.accessDenied");
        }
        platformSessionService.establishSession(principal, request);
        return principal;
    }

    private void validateAndConsumeState(String actual, HttpSession session) {
        Object expectedValue = session == null ? null : session.getAttribute(SESSION_STATE_ATTRIBUTE);
        if (session != null) {
            session.removeAttribute(SESSION_STATE_ATTRIBUTE);
        }
        if (!(expectedValue instanceof String expected)
                || !MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8),
                        actual.getBytes(StandardCharsets.UTF_8))) {
            throw new AuthFlowException(HttpStatus.BAD_REQUEST, "error.auth.feishu.invalidState");
        }
    }
}
