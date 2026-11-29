package com.tschanz.aigeny.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

@JsonTest
class ChatDtoJsonTest {

    @Autowired
    JacksonTester<ChatRequest> requestJson;
    @Autowired
    JacksonTester<ChatResponse> responseJson;
    @Autowired
    JacksonTester<ErrorResponse> errorJson;

    @Test
    void deserializesRequest() throws Exception {
        String json = """
                {"messages":[{"sender":"USER","timestamp":"2026-11-29T14:00:00Z",
                "parts":[{"type":"TEXT","text":"hi\\nthere"}]}]}""";

        ChatRequest request = requestJson.parseObject(json);

        MessageDto message = request.messages().get(0);
        assertThat(message.sender()).isEqualTo(Sender.USER);
        assertThat(message.timestamp()).isEqualTo(Instant.parse("2026-11-29T14:00:00Z"));
        assertThat(message.parts()).containsExactly(new MessagePartDto(MessagePartType.TEXT, "hi\nthere"));
    }

    @Test
    void serializesResponse() throws Exception {
        MessageDto message = new MessageDto(Sender.AIGENY, Instant.parse("2026-11-29T14:00:31Z"),
                List.of(new MessagePartDto(MessagePartType.TEXT, "hello")));

        var written = responseJson.write(new ChatResponse(message));

        assertThat(written).extractingJsonPathStringValue("$.message.sender").isEqualTo("AIGENY");
        assertThat(written).extractingJsonPathStringValue("$.message.timestamp").isEqualTo("2026-11-29T14:00:31Z");
        assertThat(written).extractingJsonPathStringValue("$.message.parts[0].type").isEqualTo("TEXT");
        assertThat(written).extractingJsonPathStringValue("$.message.parts[0].text").isEqualTo("hello");
    }

    @Test
    void serializesErrorResponse() throws Exception {
        var written = errorJson.write(ErrorResponse.of(ErrorCode.INVALID_REQUEST, "Text must not be blank."));

        assertThat(written).extractingJsonPathStringValue("$.error.code").isEqualTo("INVALID_REQUEST");
        assertThat(written).extractingJsonPathStringValue("$.error.message").isEqualTo("Text must not be blank.");
    }
}
