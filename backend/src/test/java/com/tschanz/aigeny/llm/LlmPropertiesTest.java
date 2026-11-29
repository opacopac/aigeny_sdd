package com.tschanz.aigeny.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LlmPropertiesTest {

    @Autowired
    LlmProperties properties;

    @Test
    void defaultsFromSpecAreBound() {
        assertThat(properties.model()).isEqualTo("claude-sonnet-5-5");
        assertThat(properties.maxTokens()).isEqualTo(10000);
        assertThat(properties.timeout()).isEqualTo(Duration.ofSeconds(60));
    }

    @Test
    void rejectsInvalidValues() {
        assertThatThrownBy(() -> new LlmProperties(" ", 1, Duration.ofSeconds(1), "http://x"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LlmProperties("m", 0, Duration.ofSeconds(1), "http://x"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LlmProperties("m", 1, Duration.ZERO, "http://x"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
