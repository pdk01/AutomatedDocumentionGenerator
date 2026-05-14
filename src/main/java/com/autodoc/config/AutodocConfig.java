package com.autodoc.config;

import com.autodoc.llm.GeminiClient;
import com.autodoc.llm.GenericPromptClient;
import com.autodoc.llm.LlmClient;
import com.autodoc.llm.NoOpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;

import java.util.Locale;
import java.util.concurrent.TimeUnit;
import com.github.benmanes.caffeine.cache.Caffeine;

@Configuration
@EnableConfigurationProperties(AutodocProperties.class)
public class AutodocConfig {
    @Bean
    public CaffeineCacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager("llmSummaries");
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(2, TimeUnit.HOURS));
        return manager;
    }

    @Bean
    public LlmClient llmClient(AutodocProperties properties) {
        String provider = properties.getLlm().getProvider();
        if (provider == null) {
            provider = "generic";
        }
        switch (provider.toLowerCase(Locale.ROOT)) {
            case "gemini":
                return new GeminiClient(properties);
            case "disabled":
                return new NoOpClient();
            case "generic":
            default:
                return new GenericPromptClient(properties);
        }
    }
}
