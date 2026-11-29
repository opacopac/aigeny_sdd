# language: en
@UC-003
Feature: UC-003 Configure LLM API key
  As a user
  I want to set, replace and remove my Anthropic API key in the browser
  So that AIgeny can use the LLM with my own key

  @main-flow @BR-3
  Scenario: Without a key the chat is disabled and the hint is shown
    Given the AIgeny web application is open
    Then the LLM status is "token missing"
    And the token button is labelled "Set token"
    And the model is "claude-sonnet-5-5"
    And the key hint "Enter your Anthropic API key in the settings to start chatting." is shown
    And the user text input is disabled
    And the send button is disabled
    And no chat request has been sent

  @main-flow
  Scenario: Set the key with the Save button
    Given the AIgeny web application is open
    When the user clicks the token button
    Then the key dialog is shown
    And the key field is empty and masked
    And the save key button is disabled
    And the remove key button is not shown
    When the user enters the API key "  sk-ant-new-key  "
    Then the save key button is enabled
    When the user clicks the save key button
    Then the key dialog is closed
    And the LLM status is "connected"
    And the token button is labelled "Edit token"
    And the key hint is hidden
    And the user text input is enabled and has the focus
    And the browser stores the API key "sk-ant-new-key"
    And the key "sk-ant-new-key" is not displayed on the page

  @main-flow
  Scenario: Set the key with Enter
    Given the AIgeny web application is open
    When the user clicks the token button
    And the user enters the API key "sk-ant-new-key"
    And the user presses Enter in the key field
    Then the key dialog is closed
    And the LLM status is "connected"

  @alternative-flow
  Scenario: A whitespace-only key cannot be saved
    Given the AIgeny web application is open
    When the user clicks the token button
    And the user enters the API key "    "
    Then the save key button is disabled

  @alternative-flow
  Scenario Outline: Cancel the dialog without saving
    Given the AIgeny web application is open
    When the user clicks the token button
    And the user enters the API key "sk-ant-draft"
    And <cancel>
    Then the key dialog is closed
    And the LLM status is "token missing"
    And the browser stores no API key

    Examples:
      | cancel                              |
      | the user clicks the cancel key button |
      | the user presses Escape             |

  @main-flow
  Scenario: The key is kept after reloading the page
    Given the AIgeny web application is open
    And the user has saved the API key "sk-ant-persisted"
    When the user reloads the page
    Then the LLM status is "connected"
    And the token button is labelled "Edit token"
    And the user text input is enabled
    And the browser stores the API key "sk-ant-persisted"

  @alternative-flow
  Scenario: Replace the key and use the new one
    Given the AIgeny web application is open
    And an Anthropic API key is configured
    When the user clicks the token button
    Then the key dialog is shown
    And the key field is empty and masked
    And the remove key button is shown
    When the user enters the API key "sk-ant-replaced"
    And the user clicks the save key button
    Then the LLM status is "connected"
    And the browser stores the API key "sk-ant-replaced"
    When the user sends the message "Hello AIgeny"
    Then the last chat request carries the API key "sk-ant-replaced"

  @alternative-flow
  Scenario: Remove the key
    Given the AIgeny web application is open
    And an Anthropic API key is configured
    When the user clicks the token button
    And the user clicks the remove key button
    Then the key dialog is closed
    And the LLM status is "token missing"
    And the token button is labelled "Set token"
    And the key hint "Enter your Anthropic API key in the settings to start chatting." is shown
    And the user text input is disabled
    And the browser stores no API key

  @alternative-flow
  Scenario: The removal is kept after reloading the page
    Given the AIgeny web application is open
    And an Anthropic API key is configured
    And the user clicks the token button
    And the user clicks the remove key button
    When the user reloads the page
    Then the LLM status is "token missing"
    And the browser stores no API key

  @alternative-flow
  Scenario: Removing the key keeps the conversation
    Given the AIgeny web application is open
    And an Anthropic API key is configured
    And the user has sent the message "Hello AIgeny"
    When the user clicks the token button
    And the user clicks the remove key button
    Then the chat shows the user message "Hello AIgeny"
    And the chat shows the AIgeny reply "Hello AIgeny"
    And the send button is disabled
