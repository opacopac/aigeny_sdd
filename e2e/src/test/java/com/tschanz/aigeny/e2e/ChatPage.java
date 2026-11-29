package com.tschanz.aigeny.e2e;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import java.util.List;

/** Page object for the chat page. */
public class ChatPage {

    private final Page page;
    private final String baseUrl;

    ChatPage(Page page, String baseUrl) {
        this.page = page;
        this.baseUrl = baseUrl;
    }

    Page page() {
        return page;
    }

    void open() {
        page.navigate(baseUrl);
    }

    void reload() {
        page.reload();
    }

    Locator userInput() {
        return page.getByTestId("user-input");
    }

    Locator sendButton() {
        return page.getByTestId("send-button");
    }

    Locator clearButton() {
        return page.getByTestId("clear-button");
    }

    Locator pendingIndicator() {
        return page.getByTestId("pending-indicator");
    }

    Locator errorNotice() {
        return page.getByTestId("error-notice");
    }

    Locator sidebarTagline() {
        return page.getByTestId("sidebar-tagline");
    }

    Locator llmStatus() {
        return page.getByTestId("llm-status");
    }

    Locator llmModel() {
        return page.getByTestId("llm-model");
    }

    Locator tokenButton() {
        return page.getByTestId("token-button");
    }

    Locator keyHint() {
        return page.getByTestId("key-hint");
    }

    Locator keyDialog() {
        return page.getByTestId("key-dialog");
    }

    Locator keyInput() {
        return page.getByTestId("key-input");
    }

    Locator keySaveButton() {
        return page.getByTestId("key-save-button");
    }

    Locator keyCancelButton() {
        return page.getByTestId("key-cancel-button");
    }

    Locator keyRemoveButton() {
        return page.getByTestId("key-remove-button");
    }

    /** Types like a user (appends at the caret). */
    void type(String text) {
        userInput().pressSequentially(text);
    }

    void send(String text) {
        userInput().fill(text);
        sendButton().click();
    }

    void pressKey(String key) {
        page.keyboard().press(key);
    }

    List<String> messageTexts(String sender) {
        return page.locator("[data-testid=message][data-sender=" + sender + "] .message__bubble").allTextContents();
    }

    /** All messages in display order as {sender, text}. */
    List<List<String>> messages() {
        return page.getByTestId("message").all().stream()
                .map(m -> List.of(
                        m.getAttribute("data-sender"),
                        m.locator(".message__bubble").textContent()))
                .toList();
    }

    String inputValue() {
        return userInput().inputValue();
    }
}
