package com.tschanz.aigeny.llm;

import com.tschanz.aigeny.chat.ChatService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LlmConfiguration {

    @Bean
    ChatService chatService(LlmProperties properties, Clock clock) {
        return new LlmChatService(properties, clock);
    }
}
