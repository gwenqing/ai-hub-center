package com.iflytek.skillhub.auth.feishu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FeishuClaimsExtractorTest {

    private FeishuClaimsExtractor extractor;

    @BeforeEach
    void setUp() {
        FeishuProperties properties = new FeishuProperties();
        properties.setEnterpriseDomain("inovance.com");
        extractor = new FeishuClaimsExtractor(properties);
    }

    @Test
    void usesUnionIdAsSubjectAndPrefersEnterpriseEmail() {
        var claims = extractor.extract(new FeishuClient.FeishuUserInfo(
                "张三", "San Zhang", "https://example.com/avatar.png", "ou_1", "on_1",
                "personal@example.com", "zhangsan@inovance.com", "u_1", "tenant_1"));

        assertThat(claims.provider()).isEqualTo("feishu");
        assertThat(claims.subject()).isEqualTo("on_1");
        assertThat(claims.email()).isEqualTo("zhangsan@inovance.com");
        assertThat(claims.emailVerified()).isTrue();
        assertThat(claims.providerLogin()).isEqualTo("张三");
        assertThat(claims.extra()).containsEntry("avatar_url", "https://example.com/avatar.png");
    }

    @Test
    void createsStablePseudoEmailWhenFeishuReturnsNoEmail() {
        var claims = extractor.extract(new FeishuClient.FeishuUserInfo(
                "李四", null, null, "ou_2", "on_2", null, null, null, null));

        assertThat(claims.email()).isEqualTo("on_2@inovance.com");
        assertThat(claims.emailVerified()).isFalse();
        assertThat(claims.extra()).containsEntry("open_id", "ou_2");
    }
}
