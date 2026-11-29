package com.tschanz.aigeny.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ChatController.class)
@ExtendWith(OutputCaptureExtension.class)
class ChatControllerTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    ChatService chatService;

    private static String message(String sender, String partsJson) {
        return "{\"sender\":\"" + sender + "\",\"timestamp\":\"2026-11-29T14:00:00Z\",\"parts\":" + partsJson + "}";
    }

    private static String text(String t) {
        return "[{\"type\":\"TEXT\",\"text\":\"" + t + "\"}]";
    }

    private ResultActions postJson(String body) throws Exception {
        return mvc.perform(post("/api/chat").header("X-Anthropic-Api-Key", "test-key")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions postMessages(String... messages) throws Exception {
        return postJson("{\"messages\":[" + String.join(",", messages) + "]}");
    }

    private void assertInvalid(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());
    }

    @Test
    void returnsReplyForValidConversation() throws Exception {
        when(chatService.reply(any(), any())).thenReturn(new Message(Sender.AIGENY, Instant.parse("2026-11-29T14:00:31Z"),
                List.of(new MessagePart(MessagePartType.TEXT, "hello"))));

        postMessages(message("USER", text("hi")), message("AIGENY", text("hi")), message("USER", text("hello")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message.sender").value("AIGENY"))
                .andExpect(jsonPath("$.message.timestamp").value("2026-11-29T14:00:31Z"))
                .andExpect(jsonPath("$.message.parts[0].type").value("TEXT"))
                .andExpect(jsonPath("$.message.parts[0].text").value("hello"));
    }

    @Test
    void acceptsTextOfExactlyMaxLength() throws Exception {
        when(chatService.reply(any(), any())).thenReturn(new Message(Sender.AIGENY, Instant.now(),
                List.of(new MessagePart(MessagePartType.TEXT, "ok"))));

        postMessages(message("USER", text("a".repeat(4096)))).andExpect(status().isOk());
    }

    @Test
    void rejectsTextLongerThanMax() throws Exception {
        assertInvalid(postMessages(message("USER", text("a".repeat(4097)))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\\n\\t"})
    void rejectsBlankText(String blank) throws Exception {
        assertInvalid(postMessages(message("USER", text(blank))));
    }

    @Test
    void rejectsMissingText() throws Exception {
        assertInvalid(postMessages(message("USER", "[{\"type\":\"TEXT\"}]")));
    }

    @Test
    void rejectsMissingOrEmptyMessages() throws Exception {
        assertInvalid(postJson("{}"));
        assertInvalid(postJson("{\"messages\":[]}"));
    }

    @Test
    void rejectsLastMessageNotFromUser() throws Exception {
        assertInvalid(postMessages(message("USER", text("hi")), message("AIGENY", text("hi"))));
    }

    @Test
    void rejectsMessageWithoutParts() throws Exception {
        assertInvalid(postMessages(message("USER", "[]")));
    }

    @Test
    void rejectsMalformedBodyAndUnknownEnumValues() throws Exception {
        assertInvalid(postJson("not json"));
        assertInvalid(postMessages(message("ROBOT", text("hi"))));
    }

    @Test
    void passesTheKeyHeaderToTheService() throws Exception {
        when(chatService.reply(any(), eq("test-key"))).thenReturn(new Message(Sender.AIGENY, Instant.now(),
                List.of(new MessagePart(MessagePartType.TEXT, "ok"))));

        postMessages(message("USER", text("hi"))).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void returnsUnauthorizedWhenKeyHeaderIsBlank(String key) throws Exception {
        mvc.perform(post("/api/chat").header("X-Anthropic-Api-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messages\":[" + message("USER", text("hi")) + "]}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        verifyNoInteractions(chatService);
    }

    @Test
    void returnsUnauthorizedWhenKeyHeaderIsMissing() throws Exception {
        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messages\":[" + message("USER", text("hi")) + "]}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void returnsUnauthorizedWhenProviderRejectsTheKey() throws Exception {
        when(chatService.reply(any(), any())).thenThrow(new UnauthorizedException("The API key was rejected."));

        postMessages(message("USER", text("hi")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void returnsBadGatewayWhenTheLlmCallFails() throws Exception {
        when(chatService.reply(any(), any())).thenThrow(new UpstreamException("Provider answered with HTTP 500."));

        postMessages(message("USER", text("hi")))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error.code").value("UPSTREAM_ERROR"))
                .andExpect(jsonPath("$.error.message").value("The LLM request failed."));
    }

    @Test
    void returnsInternalErrorWithoutLeakingDetails() throws Exception {
        when(chatService.reply(any(), any())).thenThrow(new RuntimeException("secret detail"));

        postMessages(message("USER", text("hi")))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.error.message").value("Internal server error."));
    }

    @Test
    void logsFailuresWithTheSpecifiedLevels(CapturedOutput output) throws Exception {
        postJson("{\"messages\":[]}");
        assertThat(output.getAll()).contains("WARN").contains("INVALID_REQUEST");

        doThrow(new UnauthorizedException("The API key was rejected.")).when(chatService).reply(any(), any());
        postMessages(message("USER", text("hi")));
        assertThat(output.getAll()).contains("UNAUTHORIZED").contains("The API key was rejected.");

        doThrow(new UpstreamException("Provider answered with HTTP 500.")).when(chatService).reply(any(), any());
        postMessages(message("USER", text("hi")));
        assertThat(output.getAll()).contains("UPSTREAM_ERROR").contains("Provider answered with HTTP 500.");

        doThrow(new RuntimeException("boom")).when(chatService).reply(any(), any());
        postMessages(message("USER", text("hi")));
        assertThat(output.getAll()).contains("ERROR").contains("java.lang.RuntimeException: boom");
    }

    @Test
    void logsEachRequestWithoutHeadersOrBody(CapturedOutput output) throws Exception {
        when(chatService.reply(any(), any())).thenReturn(new Message(Sender.AIGENY, Instant.now(),
                List.of(new MessagePart(MessagePartType.TEXT, "ok"))));

        postMessages(message("USER", text("private words")));

        assertThat(output.getAll()).contains("HTTP POST /api/chat -> 200")
                .doesNotContain("test-key").doesNotContain("private words");
    }
}
