package com.tschanz.aigeny.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class ChatSteps {

    private static final String GREETING = "Hi, I'm AIgeny. How can I help?";

    private final ChatWorld world;

    public ChatSteps(ChatWorld world) {
        this.world = world;
    }

    private ChatPage chat() {
        return world.chat();
    }

    private static void eventually(Runnable assertion) {
        await().atMost(Duration.ofSeconds(5)).pollInterval(Duration.ofMillis(50)).untilAsserted(assertion::run);
    }

    // --- Given ---

    @Given("an Anthropic API key is configured")
    public void apiKeyIsConfigured() {
        world.configureApiKey(ChatWorld.DEFAULT_API_KEY);
    }

    @Given("the AIgeny web application is open")
    public void applicationIsOpen() {
        chat().open();
    }

    @Given("the chat shows only the initial greeting {string}")
    public void chatShowsOnlyGreeting(String greeting) {
        eventually(() -> assertThat(chat().messages()).containsExactly(List.of("AIGENY", greeting)));
    }

    @Given("the backend answers slowly")
    public void backendAnswersSlowly() {
        world.backendAnswersSlowly();
    }

    @Given("the backend is unreachable")
    public void backendIsUnreachable() {
        world.backendAborts();
    }

    @Given("the backend returns HTTP {int} with the error code {string}")
    public void backendReturnsError(int status, String code) {
        world.backendRespondsWith(status, code);
    }

    @Given("the backend returns an error")
    public void backendReturnsAnError() {
        world.backendRespondsWith(500, "INTERNAL_ERROR");
    }

    @When("the backend is available again")
    public void backendIsAvailableAgain() {
        world.backendWorks();
    }

    @Given("the user has sent the message {string}")
    public void userHasSent(String text) {
        chat().send(text);
        assertThat(chat().userInput()).isEnabled();
    }

    // --- When ---

    @When("the user types {string} into the user text input")
    public void userTypes(String text) {
        chat().type(text);
    }

    @When("the user pastes a text of {int} characters into the user text input")
    public void userPastes(int length) {
        chat().userInput().fill("x".repeat(length));
    }

    @When("the user clicks the send button")
    public void userClicksSend() {
        chat().sendButton().click();
    }

    @When("the user presses Tab")
    public void userPressesTab() {
        chat().pressKey("Tab");
    }

    @When("the user presses Enter")
    public void userPressesEnter() {
        chat().pressKey("Enter");
    }

    @When("the user presses Shift+Enter")
    public void userPressesShiftEnter() {
        chat().pressKey("Shift+Enter");
    }

    @When("the user activates the focused send button with the keyboard")
    public void userActivatesFocusedSendButton() {
        chat().pressKey("Enter");
    }

    @When("the user sends the message {string}")
    public void userSends(String text) {
        chat().send(text);
    }

    @When("the backend answers")
    public void backendAnswers() {
        eventually(() -> assertThat(world.hasHeldRequest()).isTrue());
        world.releaseHeldRequest();
    }

    @When("the user reloads the page")
    public void userReloads() {
        chat().reload();
    }

    // --- Then ---

    @Then("the chat shows the AIgeny message {string}")
    public void chatShowsAigenyMessage(String text) {
        eventually(() -> assertThat(chat().messageTexts("AIGENY")).contains(text));
    }

    @Then("the chat shows the AIgeny reply {string}")
    public void chatShowsAigenyReply(String text) {
        eventually(() -> assertThat(chat().messageTexts("AIGENY")).contains(text));
    }

    @Then("the chat shows the AIgeny reply with the lines {string} and {string}")
    public void chatShowsAigenyReplyWithLines(String first, String second) {
        chatShowsAigenyReply(first + "\n" + second);
    }

    @Then("the chat shows the user message {string}")
    public void chatShowsUserMessage(String text) {
        eventually(() -> assertThat(chat().messageTexts("USER")).contains(text));
    }

    @Then("the chat shows the user message with the lines {string} and {string}")
    public void chatShowsUserMessageWithLines(String first, String second) {
        chatShowsUserMessage(first + "\n" + second);
    }

    @Then("the chat shows only the initial greeting")
    public void chatShowsOnlyInitialGreeting() {
        chatShowsOnlyGreeting(GREETING);
    }

    @Then("the chat shows the following messages in order:")
    public void chatShowsMessagesInOrder(DataTable table) {
        List<List<String>> expected = table.asMaps().stream()
                .map((Map<String, String> row) -> List.of(row.get("sender"), row.get("text")))
                .toList();
        eventually(() -> assertThat(chat().messages()).isEqualTo(expected));
    }

    @Then("the chat shows the error notice {string}")
    public void chatShowsErrorNotice(String text) {
        assertThat(chat().errorNotice()).hasText(text);
    }

    @When("the user clicks the clear chat button")
    public void userClicksClear() {
        chat().clearButton().click();
    }

    @Then("the clear chat button is disabled")
    public void clearButtonIsDisabled() {
        assertThat(chat().clearButton()).isDisabled();
    }

    @Then("the clear chat button is enabled")
    public void clearButtonIsEnabled() {
        assertThat(chat().clearButton()).isEnabled();
    }

    @Then("the clear chat button has the focus")
    public void clearButtonHasFocus() {
        assertThat(chat().clearButton()).isFocused();
    }

    @Then("the error notice is not shown")
    public void errorNoticeIsNotShown() {
        assertThat(chat().errorNotice()).hasCount(0);
    }

    @Then("the send button is enabled")
    public void sendButtonIsEnabled() {
        assertThat(chat().sendButton()).isEnabled();
    }

    @Then("the send button is disabled")
    public void sendButtonIsDisabled() {
        assertThat(chat().sendButton()).isDisabled();
    }

    @Then("the send button has the focus")
    public void sendButtonHasFocus() {
        assertThat(chat().sendButton()).isFocused();
    }

    @Then("the user text input is empty")
    public void userInputIsEmpty() {
        assertThat(chat().userInput()).isEmpty();
    }

    @Then("the user text input is disabled")
    public void userInputIsDisabled() {
        assertThat(chat().userInput()).isDisabled();
    }

    @Then("the user text input is enabled")
    public void userInputIsEnabled() {
        assertThat(chat().userInput()).isEnabled();
    }

    @Then("the user text input is enabled and has the focus")
    public void userInputIsEnabledAndFocused() {
        assertThat(chat().userInput()).isEnabled();
        assertThat(chat().userInput()).isFocused();
    }

    @Then("the user text input contains two lines {string} and {string}")
    public void userInputContainsTwoLines(String first, String second) {
        assertThat(chat().inputValue()).isEqualTo(first + "\n" + second);
    }

    @Then("the user text input contains no new line")
    public void userInputContainsNoNewLine() {
        assertThat(chat().inputValue()).doesNotContain("\n");
    }

    @Then("the user text input contains {int} characters")
    public void userInputContainsCharacters(int count) {
        assertThat(chat().inputValue()).hasSize(count);
    }

    @Then("the pending indicator is shown")
    public void pendingIndicatorIsShown() {
        assertThat(chat().pendingIndicator()).isVisible();
    }

    @Then("the pending indicator is hidden")
    public void pendingIndicatorIsHidden() {
        assertThat(chat().pendingIndicator()).isHidden();
    }

    @Then("the sidebar tagline is {string}")
    public void sidebarTaglineIs(String text) {
        assertThat(chat().sidebarTagline()).hasText(text);
    }
}
