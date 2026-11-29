package com.tschanz.aigeny.e2e;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Per-scenario state: a fresh browser context and page, and the stubbed {@code POST /api/chat}.
 * No scenario reaches the real chat endpoint or the LLM; the stub echoes the last message text.
 */
public class ChatWorld {

    static final String API_KEY_HEADER = "X-Anthropic-Api-Key";
    static final String API_KEY_STORAGE_NAME = "aigeny.anthropicApiKey";
    static final String DEFAULT_API_KEY = "sk-ant-e2e-key";

    private static final Pattern TEXT = Pattern.compile("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final AtomicReference<Consumer<Route>> backend = new AtomicReference<>(ChatWorld::echo);
    private final AtomicReference<Route> heldRoute = new AtomicReference<>();
    private final List<String> apiKeyHeaders = new CopyOnWriteArrayList<>();
    private BrowserContext context;
    private ChatPage chat;

    void start() {
        TestEnvironment env = TestEnvironment.get();
        context = env.browser().newContext();
        Page page = context.newPage();
        page.route("**/api/chat", route -> {
            apiKeyHeaders.add(String.valueOf(route.request().headerValue(API_KEY_HEADER)));
            backend.get().accept(route);
        });
        chat = new ChatPage(page, env.baseUrl());
    }

    void stop() {
        context.close();
    }

    ChatPage chat() {
        return chat;
    }

    /** Stores the key in the already opened page and reloads it, as the app reads the key at start. */
    void configureApiKey(String key) {
        chat.page().evaluate("k => window.localStorage.setItem('" + API_KEY_STORAGE_NAME + "', k)", key);
        chat.reload();
    }

    /** The API key header values of all chat requests so far ("null" if a request had none). */
    List<String> apiKeyHeaders() {
        return apiKeyHeaders;
    }

    void backendWorks() {
        backend.set(ChatWorld::echo);
    }

    void backendAborts() {
        backend.set(Route::abort);
    }

    void backendRespondsWith(int status, String errorCode) {
        String body = "{\"error\":{\"code\":\"" + errorCode + "\",\"message\":\"simulated\"}}";
        backend.set(route -> route.fulfill(new Route.FulfillOptions()
                .setStatus(status)
                .setContentType("application/json")
                .setBody(body)));
    }

    /** Holds the request until {@link #releaseHeldRequest()} is called. */
    void backendAnswersSlowly() {
        backend.set(heldRoute::set);
    }

    void releaseHeldRequest() {
        Route route = heldRoute.getAndSet(null);
        if (route == null) {
            throw new IllegalStateException("No request is being held");
        }
        backend.set(ChatWorld::echo);
        echo(route);
    }

    boolean hasHeldRequest() {
        return heldRoute.get() != null;
    }

    /** Answers with the text of the last message in the request (still JSON-escaped, so line breaks survive). */
    private static void echo(Route route) {
        Matcher matcher = TEXT.matcher(route.request().postData());
        String text = "";
        while (matcher.find()) {
            text = matcher.group(1);
        }
        String body = "{\"message\":{\"sender\":\"AIGENY\",\"timestamp\":\"" + Instant.now()
                + "\",\"parts\":[{\"type\":\"TEXT\",\"text\":\"" + text + "\"}]}}";
        route.fulfill(new Route.FulfillOptions().setStatus(200).setContentType("application/json").setBody(body));
    }
}
