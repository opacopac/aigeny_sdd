package com.tschanz.aigeny.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Duration;

public class ApiKeySteps {

    private final ChatWorld world;

    public ApiKeySteps(ChatWorld world) {
        this.world = world;
    }

    private ChatPage chat() {
        return world.chat();
    }

    // --- Given / When ---

    @Given("the backend rejects the API key")
    public void backendRejectsKey() {
        world.backendRespondsWith(401, "UNAUTHORIZED");
    }

    @When("the user clicks the token button")
    public void userClicksTokenButton() {
        chat().tokenButton().click();
    }

    @When("the user enters the API key {string}")
    public void userEntersKey(String key) {
        chat().keyInput().fill(key);
    }

    @When("the user clicks the save key button")
    public void userClicksSave() {
        chat().keySaveButton().click();
    }

    @When("the user presses Enter in the key field")
    public void userPressesEnterInKeyField() {
        chat().keyInput().press("Enter");
    }

    @When("the user clicks the cancel key button")
    public void userClicksCancel() {
        chat().keyCancelButton().click();
    }

    @When("the user presses Escape")
    public void userPressesEscape() {
        chat().pressKey("Escape");
    }

    @When("the user clicks the remove key button")
    public void userClicksRemove() {
        chat().keyRemoveButton().click();
    }

    @Given("the user has saved the API key {string}")
    public void userHasSavedKey(String key) {
        userClicksTokenButton();
        userEntersKey(key);
        userClicksSave();
        assertThat(chat().keyDialog()).isHidden();
    }

    // --- Then ---

    @Then("the LLM status is {string}")
    public void llmStatusIs(String text) {
        assertThat(chat().llmStatus()).hasText(text);
    }

    @Then("the token button is labelled {string}")
    public void tokenButtonLabel(String text) {
        assertThat(chat().tokenButton()).hasText(text);
    }

    @Then("the model is {string}")
    public void modelIs(String text) {
        assertThat(chat().llmModel()).hasText(text);
    }

    @Then("the key hint {string} is shown")
    public void keyHintShown(String text) {
        assertThat(chat().keyHint()).isVisible();
        assertThat(chat().keyHint()).hasText(text);
    }

    @Then("the key hint is hidden")
    public void keyHintHidden() {
        assertThat(chat().keyHint()).isHidden();
    }

    @Then("the key dialog is shown")
    public void keyDialogShown() {
        assertThat(chat().keyDialog()).isVisible();
    }

    @Then("the key dialog is closed")
    public void keyDialogClosed() {
        assertThat(chat().keyDialog()).isHidden();
    }

    @Then("the key field is empty and masked")
    public void keyFieldEmptyAndMasked() {
        assertThat(chat().keyInput()).isEmpty();
        assertThat(chat().keyInput()).hasAttribute("type", "password");
    }

    @Then("the save key button is disabled")
    public void saveKeyDisabled() {
        assertThat(chat().keySaveButton()).isDisabled();
    }

    @Then("the save key button is enabled")
    public void saveKeyEnabled() {
        assertThat(chat().keySaveButton()).isEnabled();
    }

    @Then("the remove key button is shown")
    public void removeKeyShown() {
        assertThat(chat().keyRemoveButton()).isVisible();
    }

    @Then("the remove key button is not shown")
    public void removeKeyNotShown() {
        assertThat(chat().keyRemoveButton()).isHidden();
    }

    @Then("the key {string} is not displayed on the page")
    public void keyNotDisplayed(String key) {
        assertThat(chat().page().locator("body")).not().containsText(key);
    }

    @Then("the browser stores the API key {string}")
    public void browserStoresKey(String key) {
        assertThat(storedKey()).isEqualTo(key);
    }

    @Then("the browser stores no API key")
    public void browserStoresNoKey() {
        assertThat(storedKey()).isNull();
    }

    @Then("the last chat request carries the API key {string}")
    public void lastRequestCarriesKey(String key) {
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(world.apiKeyHeaders()).isNotEmpty();
            assertThat(world.apiKeyHeaders().get(world.apiKeyHeaders().size() - 1)).isEqualTo(key);
        });
    }

    @Then("no chat request has been sent")
    public void noChatRequest() {
        assertThat(world.apiKeyHeaders()).isEmpty();
    }

    private String storedKey() {
        return (String) chat().page().evaluate("k => window.localStorage.getItem(k)", ChatWorld.API_KEY_STORAGE_NAME);
    }
}
