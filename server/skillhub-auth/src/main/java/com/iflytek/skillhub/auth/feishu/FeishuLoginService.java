package com.iflytek.skillhub.auth.feishu;

import com.iflytek.skillhub.auth.exception.AuthFlowException;
import com.iflytek.skillhub.auth.oauth.OAuthLoginFlowService;
import com.iflytek.skillhub.auth.oauth.AccountDisabledException;
import com.iflytek.skillhub.auth.oauth.AccountPendingException;
import com.iflytek.skillhub.auth.rbac.PlatformPrincipal;
import com.iflytek.skillhub.auth.session.PlatformSessionService;
import com.iflytek.skillhub.domain.user.UserAccount;
import com.iflytek.skillhub.domain.user.UserAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

/** Owns Feishu QR state issuance, callback validation, and session establishment. */
@Service
public class FeishuLoginService {

    public static final String SESSION_STATE_ATTRIBUTE = "feishuOAuthState";
    private final SecureRandom secureRandom = new SecureRandom();
    private final FeishuClient feishuClient;
    private final FeishuClaimsExtractor claimsExtractor;
    private final OAuthLoginFlowService oauthLoginFlowService;
    private final PlatformSessionService platformSessionService;
    private final FeishuOrganizationDirectory organizationDirectory;
    private final UserAccountRepository userAccountRepository;

    @Autowired
    public FeishuLoginService(FeishuClient feishuClient,
                              FeishuClaimsExtractor claimsExtractor,
                              OAuthLoginFlowService oauthLoginFlowService,
                              PlatformSessionService platformSessionService,
                              FeishuOrganizationDirectory organizationDirectory,
                              UserAccountRepository userAccountRepository) {
        this.feishuClient = feishuClient;
        this.claimsExtractor = claimsExtractor;
        this.oauthLoginFlowService = oauthLoginFlowService;
        this.platformSessionService = platformSessionService;
        this.organizationDirectory = organizationDirectory;
        this.userAccountRepository = userAccountRepository;
    }

    FeishuLoginService(FeishuClient feishuClient,
                       FeishuClaimsExtractor claimsExtractor,
                       OAuthLoginFlowService oauthLoginFlowService,
                       PlatformSessionService platformSessionService) {
        this(feishuClient, claimsExtractor, oauthLoginFlowService, platformSessionService, null, null);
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
        FeishuClient.FeishuUserInfo userInfo = feishuClient.getUserInfo(userAccessToken);
        PlatformPrincipal principal;
        try {
            principal = oauthLoginFlowService.authenticate(
                    claimsExtractor.extract(userInfo));
        } catch (AccountPendingException ex) {
            throw new AuthFlowException(HttpStatus.FORBIDDEN, "error.auth.local.accountPending");
        } catch (AccountDisabledException ex) {
            throw new AuthFlowException(HttpStatus.FORBIDDEN, "error.auth.local.accountDisabled");
        } catch (OAuth2AuthenticationException ex) {
            throw new AuthFlowException(HttpStatus.FORBIDDEN, "error.auth.feishu.accessDenied");
        }
        principal = refreshDepartmentProfile(principal, userInfo);
        platformSessionService.establishSession(principal, request);
        return principal;
    }

    private PlatformPrincipal refreshDepartmentProfile(PlatformPrincipal principal, FeishuClient.FeishuUserInfo userInfo) {
        if (organizationDirectory == null || userAccountRepository == null) {
            return principal;
        }
        List<String> identifiers = Stream.of(userInfo.openId(), userInfo.userId(), userInfo.unionId())
                .filter(org.springframework.util.StringUtils::hasText)
                .distinct()
                .toList();
        FeishuOrganizationDirectory.HrUser hrUser = organizationDirectory.findActiveUser(identifiers)
                .orElse(null);
        UserAccount user = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user account not found"));
        user.setDeptId(hrUser != null ? hrUser.deptId() : null);
        user.setDeptLvlAllId(hrUser != null ? hrUser.deptPath() : null);
        user.setDeptName(hrUser != null ? hrUser.deptName() : null);
        userAccountRepository.save(user);
        return new PlatformPrincipal(
                principal.userId(), principal.displayName(), principal.email(), principal.avatarUrl(),
                principal.oauthProvider(), principal.platformRoles(), user.getDeptId(),
                user.getDeptLvlAllId(), user.getDeptName());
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
