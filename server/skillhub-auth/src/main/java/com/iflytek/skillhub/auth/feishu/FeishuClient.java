package com.iflytek.skillhub.auth.feishu;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.iflytek.skillhub.auth.exception.AuthFlowException;
import java.time.Duration;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Minimal Feishu OpenAPI client used by the browser login flow. */
@Component
public class FeishuClient {

    static final String TENANT_TOKEN_CACHE_KEY = "feishu:tenant_token";
    private static final long TOKEN_EXPIRY_SAFETY_SECONDS = 600;

    private final FeishuProperties properties;
    private final StringRedisTemplate redisTemplate;
    private final RestClient restClient;

    public FeishuClient(FeishuProperties properties,
                        StringRedisTemplate redisTemplate,
                        RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.redisTemplate = redisTemplate;
        this.restClient = restClientBuilder
                .baseUrl(properties.getApiBaseUrl())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public String getTenantAccessToken() {
        String cached = redisTemplate.opsForValue().get(TENANT_TOKEN_CACHE_KEY);
        if (StringUtils.hasText(cached)) {
            return cached;
        }
        assertConfigured();
        TenantTokenResponse response = call(() -> restClient.post()
                .uri("/open-apis/auth/v3/tenant_access_token/internal/")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TenantTokenRequest(properties.getAppId(), properties.getAppSecret()))
                .retrieve()
                .body(TenantTokenResponse.class));
        if (response == null || response.code() != 0 || !StringUtils.hasText(response.tenantAccessToken())) {
            throw upstreamFailure(response == null ? null : response.msg());
        }
        long ttl = Math.max(60, response.expire() - TOKEN_EXPIRY_SAFETY_SECONDS);
        redisTemplate.opsForValue().set(TENANT_TOKEN_CACHE_KEY, response.tenantAccessToken(), Duration.ofSeconds(ttl));
        return response.tenantAccessToken();
    }

    public String getUserAccessToken(String code) {
        assertConfigured();
        UserTokenResponse response = call(() -> restClient.post()
                .uri("/open-apis/authen/v2/oauth/token")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new UserTokenRequest(
                        "authorization_code",
                        properties.getAppId(),
                        properties.getAppSecret(),
                        code,
                        properties.getRedirectUri()))
                .retrieve()
                .body(UserTokenResponse.class));
        if (response == null || response.code() != 0 || !StringUtils.hasText(response.accessToken())) {
            throw upstreamFailure(response == null ? null : response.errorDescription());
        }
        return response.accessToken();
    }

    public FeishuUserInfo getUserInfo(String userAccessToken) {
        UserInfoResponse response = call(() -> restClient.get()
                .uri("/open-apis/authen/v1/user_info")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAccessToken)
                .retrieve()
                .body(UserInfoResponse.class));
        if (response == null || response.code() != 0 || response.data() == null) {
            throw upstreamFailure(response == null ? null : response.msg());
        }
        return response.data();
    }

    private <T> T call(UpstreamCall<T> call) {
        try {
            return call.execute();
        } catch (RestClientException ex) {
            throw upstreamFailure(null);
        }
    }

    private void assertConfigured() {
        if (!StringUtils.hasText(properties.getAppId()) || !StringUtils.hasText(properties.getAppSecret())) {
            throw new AuthFlowException(HttpStatus.SERVICE_UNAVAILABLE, "error.auth.feishu.notConfigured");
        }
    }

    private AuthFlowException upstreamFailure(String message) {
        return new AuthFlowException(
                HttpStatus.BAD_GATEWAY,
                "error.auth.feishu.upstream",
                Optional.ofNullable(message).filter(StringUtils::hasText).orElse("unknown error"));
    }

    @FunctionalInterface
    private interface UpstreamCall<T> { T execute(); }

    private record TenantTokenRequest(
            @JsonProperty("app_id") String appId,
            @JsonProperty("app_secret") String appSecret) {}

    private record TenantTokenResponse(
            int code,
            String msg,
            @JsonProperty("tenant_access_token") String tenantAccessToken,
            long expire) {}

    private record UserTokenRequest(
            @JsonProperty("grant_type") String grantType,
            @JsonProperty("client_id") String clientId,
            @JsonProperty("client_secret") String clientSecret,
            String code,
            @JsonProperty("redirect_uri") String redirectUri) {}

    private record UserTokenResponse(
            int code,
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("error_description") String errorDescription) {}

    private record UserInfoResponse(int code, String msg, FeishuUserInfo data) {}

    public record FeishuUserInfo(
            String name,
            @JsonProperty("en_name") String enName,
            @JsonProperty("avatar_url") String avatarUrl,
            @JsonProperty("open_id") String openId,
            @JsonProperty("union_id") String unionId,
            String email,
            @JsonProperty("enterprise_email") String enterpriseEmail,
            @JsonProperty("user_id") String userId,
            @JsonProperty("tenant_key") String tenantKey) {}
}
