package com.tschanz.aigeny.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatMapperTest {

    private static final Instant TS = Instant.parse("2026-11-29T14:00:00Z");

    @Test
    void mapsRequestToDomain() {
        ChatRequest request = new ChatRequest(List.of(
                new MessageDto(Sender.USER, TS, List.of(new MessagePartDto(MessagePartType.TEXT, "hi")))));

        Conversation conversation = ChatMapper.toDomain(request);

        assertThat(conversation.messages()).containsExactly(
                new Message(Sender.USER, TS, List.of(new MessagePart(MessagePartType.TEXT, "hi"))));
    }

    @Test
    void mapsDomainMessageToResponse() {
        Message message = new Message(Sender.AIGENY, TS, List.of(new MessagePart(MessagePartType.TEXT, "hi")));

        ChatResponse response = ChatMapper.toResponse(message);

        assertThat(response.message()).isEqualTo(
                new MessageDto(Sender.AIGENY, TS, List.of(new MessagePartDto(MessagePartType.TEXT, "hi"))));
    }

    @Test
    void treatsNullListsAsEmpty() {
        assertThat(ChatMapper.toDomain(new ChatRequest(null)).messages()).isEmpty();
        assertThat(ChatMapper.toDomain(new MessageDto(Sender.USER, TS, null)).parts()).isEmpty();
    }
}
