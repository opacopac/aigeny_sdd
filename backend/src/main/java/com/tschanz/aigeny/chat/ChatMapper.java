package com.tschanz.aigeny.chat;

import java.util.List;

/** Maps between API DTOs and the domain model. Null lists are treated as empty. */
public final class ChatMapper {

    private ChatMapper() {
    }

    public static Conversation toDomain(ChatRequest request) {
        List<MessageDto> messages = request.messages() == null ? List.of() : request.messages();
        return new Conversation(messages.stream().map(ChatMapper::toDomain).toList());
    }

    public static Message toDomain(MessageDto dto) {
        List<MessagePartDto> parts = dto.parts() == null ? List.of() : dto.parts();
        return new Message(dto.sender(), dto.timestamp(),
                parts.stream().map(p -> new MessagePart(p.type(), p.text())).toList());
    }

    public static MessageDto toDto(Message message) {
        return new MessageDto(message.sender(), message.timestamp(),
                message.parts().stream().map(p -> new MessagePartDto(p.type(), p.text())).toList());
    }

    public static ChatResponse toResponse(Message message) {
        return new ChatResponse(toDto(message));
    }
}
