package com.tschanz.aigeny.chat;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Real Spring stack against a stubbed Anthropic endpoint: status mapping and key confidentiality. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "aigeny.llm.timeout=700ms")
@ExtendWith(OutputCaptureExtension.class)
class ChatApiTest {

    private static final String KEY = "sk-ant-SECRET-key-123";
    private static final String BODY = """
            {"messages":[{"sender":"USER","timestamp":"2026-11-29T14:00:00Z",
            "parts":[{"type":"TEXT","text":"hi"}]}]}""";

    private static HttpServer stub;
    private static volatile int providerStatus;
    private static volatile String providerBody;
    private static volatile long providerDelayMillis;
    private static volatile String lastRequestBody;

    @BeforeAll
    static void startStub() throws IOException {
        stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        stub.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        stub.createContext("/", exchange -> {
            lastRequestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            try {
                Thread.sleep(providerDelayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] body = providerBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            try {
                exchange.sendResponseHeaders(providerStatus, body.length);
                exchange.getResponseBody().write(body);
            } catch (IOException ignored) {
                // the client gave up (timeout test)
            } finally {
                exchange.close();
            }
        });
        stub.start();
    }

    @AfterAll
    static void stopStub() {
        stub.stop(0);
    }

    @DynamicPropertySource
    static void providerUrl(DynamicPropertyRegistry registry) throws IOException {
        if (stub == null) {
            startStub();
        }
        registry.add("aigeny.llm.base-url", () -> "http://127.0.0.1:" + stub.getAddress().getPort());
    }

    @Autowired
    TestRestTemplate rest;

    @BeforeEach
    void defaults() {
        providerStatus = 200;
        providerDelayMillis = 0;
        providerBody = """
                {"id":"msg_1","type":"message","role":"assistant","model":"claude-sonnet-5-5",
                 "content":[{"type":"text","text":"Privet"}],"stop_reason":"end_turn","stop_sequence":null,
                 "usage":{"input_tokens":1,"output_tokens":1}}""";
    }

    private ResponseEntity<String> post(String body, String key) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (key != null) {
            headers.set("X-Anthropic-Api-Key", key);
        }
        return rest.postForEntity("/api/chat", new HttpEntity<>(body, headers), String.class);
    }

    private static void assertError(ResponseEntity<String> response, HttpStatus status, String code) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).contains("\"code\":\"" + code + "\"").doesNotContain(KEY);
    }

    @Test
    void returnsTheLlmReply() {
        ResponseEntity<String> response = post(BODY, KEY);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"sender\":\"AIGENY\"").contains("\"text\":\"Privet\"");
    }

    @Test
    void missingOrBlankKeyIsUnauthorized() {
        assertError(post(BODY, null), HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
        assertError(post(BODY, "  "), HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
    }

    @Test
    void providerRejectingTheKeyIsUnauthorized() {
        providerBody = "{\"type\":\"error\",\"error\":{\"type\":\"authentication_error\",\"message\":\"invalid x-api-key\"}}";
        providerStatus = 401;
        assertError(post(BODY, KEY), HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");

        providerStatus = 403;
        assertError(post(BODY, KEY), HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
    }

    @Test
    void providerErrorAndRateLimitAreBadGateway() {
        providerBody = "{\"type\":\"error\",\"error\":{\"type\":\"api_error\",\"message\":\"boom\"}}";
        providerStatus = 500;
        assertError(post(BODY, KEY), HttpStatus.BAD_GATEWAY, "UPSTREAM_ERROR");

        providerStatus = 429;
        assertError(post(BODY, KEY), HttpStatus.BAD_GATEWAY, "UPSTREAM_ERROR");
    }

    @Test
    void providerTimeoutIsBadGateway() {
        providerDelayMillis = 3000;

        assertError(post(BODY, KEY), HttpStatus.BAD_GATEWAY, "UPSTREAM_ERROR");
    }

    @Test
    void unreadableProviderReplyIsBadGateway() {
        providerBody = "not json";

        assertError(post(BODY, KEY), HttpStatus.BAD_GATEWAY, "UPSTREAM_ERROR");
    }

    @Test
    void invalidBodyIsBadRequest() {
        assertError(post("{\"messages\":[]}", KEY), HttpStatus.BAD_REQUEST, "INVALID_REQUEST");
    }

    @Test
    void logsTheLlmRequestAndResponseInFull(CapturedOutput output) {
        providerBody = providerBody.replace("Privet", "Privet, tovarishch");
        String body = """
                {"messages":[
                 {"sender":"USER","timestamp":"2026-11-29T14:00:00Z","parts":[{"type":"TEXT","text":"first question"}]},
                 {"sender":"AIGENY","timestamp":"2026-11-29T14:00:01Z","parts":[{"type":"TEXT","text":"first answer"}]},
                 {"sender":"USER","timestamp":"2026-11-29T14:00:02Z","parts":[{"type":"TEXT","text":"second question"}]}]}""";

        post(body, KEY);

        assertThat(lastRequestBody).contains("first question").contains("second question");
        assertThat(output.getAll())
                .contains("LLM request: " + lastRequestBody)
                .contains("LLM response (").contains("): " + providerBody)
                .contains("HTTP POST /api/chat -> 200");
    }

    @Test
    void doesNotLogTheBodyOfAnErrorReply(CapturedOutput output) {
        providerStatus = 502;
        providerBody = "{\"error\":\"provider internals\"}";

        post(BODY, KEY);

        assertThat(output.getAll()).contains("LLM response (").contains("): HTTP 502")
                .doesNotContain("provider internals");
    }

    @Test
    void theKeyNeverAppearsInLogsOrErrorBodies(CapturedOutput output) {
        post(BODY, KEY);
        post("{\"messages\":[]}", KEY);
        providerStatus = 401;
        providerBody = "{\"error\":\"" + KEY + "\"}";
        post(BODY, KEY);
        providerStatus = 500;
        post(BODY, KEY);
        providerDelayMillis = 3000;
        providerStatus = 200;
        post(BODY, KEY);
        providerBody = "not json";
        providerDelayMillis = 0;
        post(BODY, KEY);

        assertThat(output.getAll()).doesNotContain(KEY).doesNotContain("SECRET");
    }
}
