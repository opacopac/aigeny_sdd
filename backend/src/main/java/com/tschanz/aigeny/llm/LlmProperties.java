package com.tschanz.aigeny.llm;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** LLM settings (prefix {@code aigeny.llm}). The API key is deliberately not part of them. */
@ConfigurationProperties(prefix = "aigeny.llm")
public record LlmProperties(
        @DefaultValue("claude-sonnet-5-5") String model,
        @DefaultValue("10000") int maxTokens,
        @DefaultValue("60s") Duration timeout,
        @DefaultValue("https://api.anthropic.com") String baseUrl) {

    public LlmProperties {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("aigeny.llm.model must not be blank.");
        }
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("aigeny.llm.base-url must not be blank.");
        }
        if (maxTokens <= 0) {
            throw new IllegalArgumentException("aigeny.llm.max-tokens must be positive.");
        }
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("aigeny.llm.timeout must be positive.");
        }
    }
}
