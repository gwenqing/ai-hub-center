package com.iflytek.skillhub.config;

import java.time.Duration;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

/** Shared timeouts for synchronous HTTP integrations. */
@Configuration
public class RestClientConfiguration {

    @Bean
    RestClientCustomizer skillhubRestClientCustomizer() {
        return builder -> {
            SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
            requestFactory.setConnectTimeout(Duration.ofSeconds(5));
            requestFactory.setReadTimeout(Duration.ofSeconds(10));
            builder.requestFactory(requestFactory);
        };
    }
}
