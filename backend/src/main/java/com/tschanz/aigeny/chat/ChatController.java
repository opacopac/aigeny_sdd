package com.tschanz.aigeny.chat;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request,
            @RequestHeader(value = "X-Anthropic-Api-Key", required = false) String llmApiKey) {
        ChatRequestValidator.validate(request);
        if (llmApiKey == null || llmApiKey.isBlank()) {
            throw new UnauthorizedException("API key is missing.");
        }
        Message reply = chatService.reply(ChatMapper.toDomain(request), llmApiKey);
        return ChatMapper.toResponse(reply);
    }
}
