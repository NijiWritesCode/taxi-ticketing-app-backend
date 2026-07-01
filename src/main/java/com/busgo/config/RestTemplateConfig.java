package com.busgo.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.TimeUnit;

/**
 * Provides a shared, timeout-configured {@link RestTemplate} bean.
 *
 * <p>Without this bean, any service that injects {@code RestTemplate} via
 * {@code @RequiredArgsConstructor} will cause a {@code NoSuchBeanDefinitionException}
 * at startup (see audit issue #2).</p>
 */
@Configuration
@Slf4j
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        RequestConfig requestConfig = RequestConfig.custom()
            .setConnectionRequestTimeout(5_000, TimeUnit.MILLISECONDS)
            .setResponseTimeout(10_000, TimeUnit.MILLISECONDS)
            .build();

        CloseableHttpClient httpClient = HttpClients.custom()
            .setDefaultRequestConfig(requestConfig)
            .build();

        HttpComponentsClientHttpRequestFactory factory =
            new HttpComponentsClientHttpRequestFactory(httpClient);

        log.info("RestTemplate bean initialized with 5s connect / 10s read timeouts");
        return new RestTemplate(factory);
    }
}
