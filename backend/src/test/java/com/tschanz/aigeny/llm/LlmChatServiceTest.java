package com.tschanz.aigeny.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.tschanz.aigeny.chat.Conversation;
import com.tschanz.aigeny.chat.Message;
import com.tschanz.aigeny.chat.MessagePart;
import com.tschanz.aigeny.chat.MessagePartType;
import com.tschanz.aigeny.chat.Sender;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs LlmChatService against a local stub of the Anthropic messages endpoint. */
class LlmChatServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-29T15:00:00Z");
    private static final ObjectMapper JSON = new ObjectMapper();

    private record Captured(String path, String apiKey, JsonNode body) {
    }

    private final List<Captured> requests = new CopyOnWriteArrayList<>();
    private volatile long responseDelayMillis = 0;
    private volatile String replyText = "Hello from Claude";
    private volatile String leadingBlocks = "";
    private HttpServer server;

    @BeforeEach
    void startStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] body = exchange.getRequestBody().readAllBytes();
            requests.add(new Captured(exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("x-api-key"), JSON.readTree(body)));
            try {
                Thread.sleep(responseDelayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] response = ("""
                    {"id":"msg_1","type":"message","role":"assistant","model":"claude-sonnet-5-5",
                     "content":[%s{"type":"text","text":%s}],"stop_reason":"end_turn","stop_sequence":null,
                     "usage":{"input_tokens":5,"output_tokens":4}}""".formatted(leadingBlocks, JSON.writeValueAsString(replyText)))
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            try {
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
            } catch (IOException ignored) {
                // the client may have given up already (timeout test)
            } finally {
                exchange.close();
            }
        });
        server.start();
    }

    @AfterEach
    void stopStub() {
        server.stop(0);
    }

    private LlmChatService service(Duration timeout) {
        LlmProperties properties = new LlmProperties("claude-sonnet-5-5", 1234, timeout,
                "http://127.0.0.1:" + server.getAddress().getPort());
        return new LlmChatService(properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Message message(Sender sender, String... texts) {
        return new Message(sender, Instant.parse("2026-11-29T14:00:00Z"),
                java.util.Arrays.stream(texts).map(t -> new MessagePart(MessagePartType.TEXT, t)).toList());
    }

    @Test
    void returnsTheReplyAsAigenyMessage() {
        Message reply = service(Duration.ofSeconds(10))
                .reply(new Conversation(List.of(message(Sender.USER, "hi"))), "key-1");

        assertThat(reply).isEqualTo(new Message(Sender.AIGENY, NOW,
                List.of(new MessagePart(MessagePartType.TEXT, "Hello from Claude"))));
    }

    @Test
    void usesTheTextEvenWhenAnotherContentBlockComesFirst() {
        leadingBlocks = "{\"type\":\"thinking\",\"thinking\":\"hmm\",\"signature\":\"sig\"},";

        Message reply = service(Duration.ofSeconds(10))
                .reply(new Conversation(List.of(message(Sender.USER, "hi"))), "key-1");

        assertThat(reply.parts()).containsExactly(new MessagePart(MessagePartType.TEXT, "Hello from Claude"));
    }

    @Test
    void mapsConversationAndAddsSystemPrompt() {
        service(Duration.ofSeconds(10)).reply(new Conversation(List.of(
                message(Sender.USER, "first"),
                message(Sender.AIGENY, "answer"),
                message(Sender.USER, "line 1", "line 2"))), "key-1");

        JsonNode body = requests.get(0).body();
        assertThat(requests.get(0).path()).isEqualTo("/v1/messages");
        assertThat(body.toString()).contains(LlmChatService.SYSTEM_PROMPT);
        JsonNode messages = body.get("messages");
        assertThat(messages).hasSize(3);
        assertThat(messages.get(0).get("role").asText()).isEqualTo("user");
        assertThat(messages.get(0).toString()).contains("first");
        assertThat(messages.get(1).get("role").asText()).isEqualTo("assistant");
        assertThat(messages.get(1).toString()).contains("answer");
        assertThat(messages.get(2).get("role").asText()).isEqualTo("user");
        assertThat(messages.get(2).toString()).contains("line 1\\nline 2");
        assertThat(body.toString()).doesNotContain("2026-11-29T14:00:00Z");
    }

    @Test
    void appliesConfiguredModelAndTokenLimit() {
        service(Duration.ofSeconds(10)).reply(new Conversation(List.of(message(Sender.USER, "hi"))), "key-1");

        JsonNode body = requests.get(0).body();
        assertThat(body.get("model").asText()).isEqualTo("claude-sonnet-5-5");
        assertThat(body.get("max_tokens").asInt()).isEqualTo(1234);
    }

    @Test
    void usesTheKeyOfEachRequest() {
        LlmChatService service = service(Duration.ofSeconds(10));
        Conversation conversation = new Conversation(List.of(message(Sender.USER, "hi")));

        service.reply(conversation, "key-1");
        service.reply(conversation, "  key-2  ");

        assertThat(requests).extracting(Captured::apiKey).containsExactly("key-1", "key-2");
    }

    @Test
    void failsWhenTheProviderIsSlowerThanTheTimeout() {
        responseDelayMillis = 2000;

        assertThatThrownBy(() -> service(Duration.ofMillis(300))
                .reply(new Conversation(List.of(message(Sender.USER, "hi"))), "key-1"))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void rejectsBlankKeyWithoutCallingTheProvider() {
        LlmChatService service = service(Duration.ofSeconds(10));
        Conversation conversation = new Conversation(List.of(message(Sender.USER, "hi")));

        assertThatThrownBy(() -> service.reply(conversation, " ")).isInstanceOf(com.tschanz.aigeny.chat.UnauthorizedException.class);
        assertThatThrownBy(() -> service.reply(conversation, null)).isInstanceOf(com.tschanz.aigeny.chat.UnauthorizedException.class);
        assertThat(requests).isEmpty();
    }
}
