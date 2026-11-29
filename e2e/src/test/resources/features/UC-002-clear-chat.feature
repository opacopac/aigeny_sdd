# language: en
@UC-002
Feature: UC-002 Clear chat
  As a user
  I want to discard the current conversation
  So that I can start a new one

  Background:
    Given the AIgeny web application is open
    And the chat shows only the initial greeting "Hi, I'm AIgeny. How can I help?"
    And an Anthropic API key is configured

  @alternative-flow @1a @BR-4
  Scenario: The clear chat button is disabled while the conversation is empty
    Then the clear chat button is disabled
    When the user types "draft" into the user text input
    Then the clear chat button is disabled

  @main-flow
  Scenario: Clear the chat after a message
    Given the user has sent the message "Hello AIgeny"
    And the user types "draft" into the user text input
    When the user clicks the clear chat button
    Then the chat shows only the initial greeting
    And the user text input is empty
    And the send button is disabled
    And the clear chat button is disabled
    And the user text input is enabled and has the focus

  @main-flow @BR-3
  Scenario: Clear the chat after an error
    Given the backend returns an error
    And the user sends the message "will fail"
    And the chat shows the error notice "Something went wrong. Please try again."
    When the user clicks the clear chat button
    Then the chat shows only the initial greeting
    And the error notice is not shown

  @main-flow @BR-2
  Scenario: The next message starts a new conversation
    Given the user has sent the message "old"
    When the user clicks the clear chat button
    And the user sends the message "new"
    Then the chat shows the following messages in order:
      | sender | text                            |
      | AIGENY | Hi, I'm AIgeny. How can I help? |
      | USER   | new                             |
      | AIGENY | new                             |

  @exception-flow @1b @BR-1
  Scenario: The clear chat button is disabled while a reply is pending
    Given the backend answers slowly
    When the user sends the message "Hello AIgeny"
    Then the clear chat button is disabled
    When the backend answers
    Then the clear chat button is enabled

  @main-flow @BR-5
  Scenario: Reach the clear chat button with Tab and activate it with the keyboard
    Given the user has sent the message "Hello AIgeny"
    When the user presses Tab
    Then the clear chat button has the focus
    When the user presses Enter
    Then the chat shows only the initial greeting
