package com.tschanz.aigeny.llm;

import com.tschanz.aigeny.chat.ChatService;
import com.tschanz.aigeny.chat.Conversation;
import com.tschanz.aigeny.chat.Message;
import com.tschanz.aigeny.chat.MessagePart;
import com.tschanz.aigeny.chat.MessagePartType;
import com.tschanz.aigeny.chat.Sender;
import com.tschanz.aigeny.chat.UnauthorizedException;
import com.tschanz.aigeny.chat.UpstreamException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;import org.springframework.ai.anthropic.AnthropicChatModel;import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Replies via the Anthropic API. The client is built per request from the caller's API key,
 * so no key is ever held in configuration or state.
 */
public class LlmChatService implements ChatService {

    static final String SYSTEM_PROMPT = "You are AIgeny, a helpful chatbot. "
            + "Answer concisely and in the language of the user's last message.";

    private final LlmProperties properties;
    private final Clock clock;

    public LlmChatService(LlmProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public Message reply(Conversation conversation, String llmApiKey) {
        if (llmApiKey == null || llmApiKey.isBlank()) {
            throw new UnauthorizedException("API key is missing.");
        }
        Prompt prompt = new Prompt(toSpringAiMessages(conversation.messages()));
        String text;
        String diagnostics = "";
        try {
            ChatResponse response = buildModel(llmApiKey.trim()).call(prompt);
            text = joinText(response);
            if (text.isBlank()) {
                diagnostics = describe(response);
            }
        } catch (ProviderStatusException e) {
            if (e.status() == 401 || e.status() == 403) {
                throw new UnauthorizedException("The API key was rejected.");
            }
            throw new UpstreamException("Provider answered with HTTP " + e.status() + ".");
        } catch (RestClientException e) {
            // Cause is dropped on purpose: nothing from the failed call may reach logs or responses.
            throw new UpstreamException("Provider unreachable, timed out or answered unreadably ("
                    + e.getClass().getSimpleName() + ").");
        }
        if (text == null || text.isBlank()) {
            throw new UpstreamException("The LLM returned an empty reply" + diagnostics + ".");
        }
        return new Message(Sender.AIGENY, clock.instant(), List.of(new MessagePart(MessagePartType.TEXT, text)));
    }


    /** A reply can consist of several content blocks; thinking blocks are internal and never shown. */
    private static String joinText(ChatResponse response) {
        return response.getResults().stream()
                .filter(generation -> !isThinking(generation))
                .map(generation -> generation.getOutput().getText())
                .filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining("\n"));
    }

    private static boolean isThinking(Generation generation) {
        Map<String, Object> properties = generation.getOutput().getMetadata();
        return properties.containsKey("signature") || properties.containsKey("thinking") || properties.containsKey("data");
    }

    /** Structure only (block count, finish reasons), never content. */
    private static String describe(ChatResponse response) {
        String reasons = response.getResults().stream()
                .map(generation -> String.valueOf(generation.getMetadata().getFinishReason()))
                .collect(Collectors.joining(","));
        return " (" + response.getResults().size() + " content blocks, finish reasons: " + reasons + ")";
    }

    /** Carries only the HTTP status, never the response body. */
    static final class ProviderStatusException extends RuntimeException {
        private final int status;

        ProviderStatusException(int status) {
            super("HTTP " + status, null, false, false);
            this.status = status;
        }

        int status() {
            return status;
        }
    }

    private static final ResponseErrorHandler STATUS_ONLY = new ResponseErrorHandler() {
        @Override
        public boolean hasError(ClientHttpResponse response) throws IOException {
            return response.getStatusCode().isError();
        }

        @Override
        public void handleError(URI url, HttpMethod method, ClientHttpResponse response) throws IOException {
            throw new ProviderStatusException(response.getStatusCode().value());
        }
    };

    List<org.springframework.ai.chat.messages.Message> toSpringAiMessages(List<Message> messages) {
        List<org.springframework.ai.chat.messages.Message> result = new ArrayList<>();
        result.add(new SystemMessage(SYSTEM_PROMPT));
        for (Message message : messages) {
            String text = message.parts().stream()
                    .filter(part -> part.type() == MessagePartType.TEXT)
                    .map(MessagePart::text)
                    .collect(Collectors.joining("\n"));
            result.add(message.sender() == Sender.USER ? new UserMessage(text) : new AssistantMessage(text));
        }
        return result;
    }

    private AnthropicChatModel buildModel(String apiKey) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.timeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());
        AnthropicApi api = AnthropicApi.builder()
                .apiKey(apiKey)
                .baseUrl(properties.baseUrl())
                .restClientBuilder(RestClient.builder().requestFactory(requestFactory)
                        .requestInterceptor(new LlmExchangeLogger()))
                .responseErrorHandler(STATUS_ONLY)
                .build();
        AnthropicChatOptions options = AnthropicChatOptions.builder()
                .model(properties.model())
                .maxTokens(properties.maxTokens())
                .build();
        // Spring AI retries failed calls up to 10 times with backoff by default. That would turn a
        // 60 s timeout into minutes and re-send requests with a rejected key, so retries are off.
        RetryTemplate noRetry = RetryTemplate.builder().maxAttempts(1).build();
        return AnthropicChatModel.builder().anthropicApi(api).defaultOptions(options)
                .retryTemplate(noRetry).build();
    }
}
