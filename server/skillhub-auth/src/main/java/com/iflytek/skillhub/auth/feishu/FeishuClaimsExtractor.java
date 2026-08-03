package com.iflytek.skillhub.auth.feishu;

import com.iflytek.skillhub.auth.oauth.OAuthClaims;
import com.iflytek.skillhub.auth.oauth.OAuthClaimsExtractor;
import java.util.HashMap;
import java.util.Collections;
import java.util.Map;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Normalizes Feishu user information into SkillHub OAuth claims. */
@Component
public class FeishuClaimsExtractor implements OAuthClaimsExtractor {

    private final FeishuProperties properties;

    public FeishuClaimsExtractor(FeishuProperties properties) {
        this.properties = properties;
    }

    @Override
    public String getProvider() { return "feishu"; }

    @Override
    public OAuthClaims extract(OAuth2UserRequest request, OAuth2User oAuth2User) {
        Map<String, Object> attributes = oAuth2User.getAttributes();
        return extract(
                stringValue(attributes.get("union_id")),
                stringValue(attributes.get("name")),
                stringValue(attributes.get("email")),
                stringValue(attributes.get("enterprise_email")),
                stringValue(attributes.get("avatar_url")),
                attributes);
    }

    public OAuthClaims extract(FeishuClient.FeishuUserInfo userInfo) {
        Map<String, Object> extra = new HashMap<>();
        putIfPresent(extra, "open_id", userInfo.openId());
        putIfPresent(extra, "user_id", userInfo.userId());
        putIfPresent(extra, "tenant_key", userInfo.tenantKey());
        putIfPresent(extra, "avatar_url", userInfo.avatarUrl());
        return extract(userInfo.unionId(), userInfo.name(), userInfo.email(),
                userInfo.enterpriseEmail(), userInfo.avatarUrl(), extra);
    }

    private OAuthClaims extract(String unionId,
                                String name,
                                String email,
                                String enterpriseEmail,
                                String avatarUrl,
                                Map<String, Object> attributes) {
        if (!StringUtils.hasText(unionId)) {
            throw new IllegalArgumentException("Feishu union_id is required");
        }
        String resolvedEmail = StringUtils.hasText(enterpriseEmail) ? enterpriseEmail : email;
        boolean realEmail = StringUtils.hasText(resolvedEmail);
        if (!realEmail) {
            resolvedEmail = unionId + "@" + properties.getEnterpriseDomain();
        }
        Map<String, Object> extra = new HashMap<>(attributes);
        putIfPresent(extra, "avatar_url", avatarUrl);
        return new OAuthClaims("feishu", unionId, resolvedEmail, realEmail,
                StringUtils.hasText(name) ? name : unionId,
                Collections.unmodifiableMap(new HashMap<>(extra)));
    }

    private String stringValue(Object value) {
        return value instanceof String string ? string : null;
    }

    private void putIfPresent(Map<String, Object> target, String key, String value) {
        if (StringUtils.hasText(value)) {
            target.put(key, value);
        }
    }
}
