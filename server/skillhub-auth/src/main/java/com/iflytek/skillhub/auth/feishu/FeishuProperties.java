package com.iflytek.skillhub.auth.feishu;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuration for Feishu QR-code login. */
@Component
@ConfigurationProperties(prefix = "skillhub.feishu")
public class FeishuProperties {

    private boolean enabled;
    private String appId = "";
    private String appSecret = "";
    private String redirectUri = "";
    private String enterpriseDomain = "inovance.com";
    private String apiBaseUrl = "https://open.feishu.cn";

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getAppId() { return appId; }
    public void setAppId(String appId) { this.appId = appId; }
    public String getAppSecret() { return appSecret; }
    public void setAppSecret(String appSecret) { this.appSecret = appSecret; }
    public String getRedirectUri() { return redirectUri; }
    public void setRedirectUri(String redirectUri) { this.redirectUri = redirectUri; }
    public String getEnterpriseDomain() { return enterpriseDomain; }
    public void setEnterpriseDomain(String enterpriseDomain) { this.enterpriseDomain = enterpriseDomain; }
    public String getApiBaseUrl() { return apiBaseUrl; }
    public void setApiBaseUrl(String apiBaseUrl) { this.apiBaseUrl = apiBaseUrl; }
}
