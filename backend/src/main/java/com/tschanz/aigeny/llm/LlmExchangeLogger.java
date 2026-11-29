package com.tschanz.aigeny.llm;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/**
 * Logs the JSON bodies exchanged with the Anthropic API at INFO, exactly as sent and received.
 * Headers are never logged (the API key travels in one). Bodies of error replies are not logged either,
 * since a provider could echo the key in them; only the status is.
 */
class LlmExchangeLogger implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LlmExchangeLogger.class);

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        log.info("LLM request: {}", new String(body, StandardCharsets.UTF_8));
        long start = System.nanoTime();
        ClientHttpResponse response = execution.execute(request, body);
        long millis = (System.nanoTime() - start) / 1_000_000;
        if (response.getStatusCode().isError()) {
            log.info("LLM response ({} ms): HTTP {}", millis, response.getStatusCode().value());
            return response;
        }
        byte[] responseBody = response.getBody().readAllBytes();
        log.info("LLM response ({} ms): {}", millis, new String(responseBody, StandardCharsets.UTF_8));
        return new BufferedResponse(response, responseBody);
    }

    /** Hands the already consumed body on again, so the caller can still parse it. */
    private record BufferedResponse(ClientHttpResponse delegate, byte[] body) implements ClientHttpResponse {

        @Override
        public HttpStatusCode getStatusCode() throws IOException {
            return delegate.getStatusCode();
        }

        @Override
        public String getStatusText() throws IOException {
            return delegate.getStatusText();
        }

        @Override
        public HttpHeaders getHeaders() {
            return delegate.getHeaders();
        }

        @Override
        public InputStream getBody() {
            return new ByteArrayInputStream(body);
        }

        @Override
        public void close() {
            delegate.close();
        }
    }
}
