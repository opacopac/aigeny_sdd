# language: en
@UC-001
Feature: UC-001 Chat with AIgeny
  As a user
  I want to send a message to AIgeny and read its reply
  So that I can chat with the bot

  Background:
    Given the AIgeny web application is open
    And the chat shows only the initial greeting "Hi, I'm AIgeny. How can I help?"
    And an Anthropic API key is configured

  @main-flow @BR-4
  Scenario: The chat opens with the initial greeting
    Then the chat shows the AIgeny message "Hi, I'm AIgeny. How can I help?"
    And the send button is disabled

  @main-flow
  Scenario: Send a message with the send button and receive a reply
    When the user types "Hello AIgeny" into the user text input
    And the user clicks the send button
    Then the chat shows the user message "Hello AIgeny"
    And the chat shows the AIgeny reply "Hello AIgeny"
    And the user text input is empty

  @main-flow
  Scenario: Reach the send button with Tab and send the message
    When the user types "Hello AIgeny" into the user text input
    And the user presses Tab
    Then the send button has the focus
    When the user activates the focused send button with the keyboard
    Then the chat shows the user message "Hello AIgeny"
    And the chat shows the AIgeny reply "Hello AIgeny"

  @main-flow @BR-12
  Scenario: Send a message with Enter
    When the user types "Hello AIgeny" into the user text input
    And the user presses Enter
    Then the chat shows the user message "Hello AIgeny"
    And the chat shows the AIgeny reply "Hello AIgeny"
    And the user text input is empty

  @main-flow @step-1 @BR-12
  Scenario: Shift+Enter inserts a new line and does not send the message
    When the user types "line one" into the user text input
    And the user presses Shift+Enter
    And the user types "line two" into the user text input
    Then the user text input contains two lines "line one" and "line two"
    And the chat shows only the initial greeting

  @main-flow @BR-2
  Scenario: A multi-line message and its reply keep the line breaks
    When the user types "line one" into the user text input
    And the user presses Shift+Enter
    And the user types "line two" into the user text input
    And the user presses Enter
    Then the chat shows the user message with the lines "line one" and "line two"
    And the chat shows the AIgeny reply with the lines "line one" and "line two"

  @main-flow @BR-1
  Scenario: Messages and replies appear in order
    When the user sends the message "first"
    And the user sends the message "second"
    Then the chat shows the following messages in order:
      | sender | text                            |
      | AIGENY | Hi, I'm AIgeny. How can I help? |
      | USER   | first                           |
      | AIGENY | first                           |
      | USER   | second                          |
      | AIGENY | second                          |

  @main-flow @step-2
  Scenario: The send button is enabled once the user text input contains text
    When the user types "Hi" into the user text input
    Then the send button is enabled

  @main-flow @step-5 @BR-5
  Scenario: The input and send button are disabled while a reply is pending
    Given the backend answers slowly
    When the user sends the message "Hello AIgeny"
    Then the pending indicator is shown
    And the sidebar tagline is "AIgeny is thinking..."
    And the user text input is disabled
    And the send button is disabled
    When the backend answers
    Then the pending indicator is hidden
    And the sidebar tagline is "Ready, Comrade."
    And the user text input is enabled and has the focus
    And the send button is disabled

  @main-flow @BR-3
  Scenario: The user text input is limited to 4096 characters
    When the user pastes a text of 5000 characters into the user text input
    Then the user text input contains 4096 characters

  @alternative-flow @3a
  Scenario: The send button is disabled while the user text input is empty
    Then the send button is disabled

  @alternative-flow @3a
  Scenario: Whitespace-only input cannot be sent
    When the user types "   " into the user text input
    And the user presses Enter
    Then the send button is disabled
    And the user text input contains no new line
    And the chat shows only the initial greeting

  @exception-flow @5a @6a
  Scenario: The backend is unreachable
    Given the backend is unreachable
    When the user sends the message "Hello AIgeny"
    Then the chat shows the user message "Hello AIgeny"
    And the chat shows the error notice "Something went wrong. Please try again."
    And the sidebar tagline is "Ready, Comrade."
    And the user text input is enabled and has the focus

  @exception-flow @5a @6a
  Scenario Outline: The backend returns an error response
    Given the backend returns HTTP <status> with the error code "<code>"
    When the user sends the message "Hello AIgeny"
    Then the chat shows the user message "Hello AIgeny"
    And the chat shows the error notice "Something went wrong. Please try again."

    Examples:
      | status | code            |
      | 400    | INVALID_REQUEST |
      | 500    | INTERNAL_ERROR  |
      | 502    | UPSTREAM_ERROR  |

  @exception-flow @6b
  Scenario: The LLM provider rejects the API key
    Given the backend rejects the API key
    When the user sends the message "Hello AIgeny"
    Then the chat shows the user message "Hello AIgeny"
    And the chat shows the error notice "Your API key was rejected. Please check it in the settings."
    And the LLM status is "connected"
    And the user text input is enabled and has the focus
    When the backend is available again
    And the user sends the message "retry"
    Then the chat shows the AIgeny reply "retry"

  @main-flow @BR-9
  Scenario: The API key is sent in a header with every request
    When the user sends the message "Hello AIgeny"
    Then the chat shows the AIgeny reply "Hello AIgeny"
    And the last chat request carries the API key "sk-ant-e2e-key"

  @exception-flow @5a @6a
  Scenario: The earlier conversation is kept and chatting can continue after an error
    Given the user has sent the message "before"
    And the backend returns an error
    When the user sends the message "will fail"
    Then the chat shows the error notice "Something went wrong. Please try again."
    And the chat shows the user message "before"
    When the backend is available again
    And the user sends the message "will work"
    Then the chat shows the AIgeny reply "will work"

  @postcondition
  Scenario: The conversation is not persisted across page reloads
    Given the user has sent the message "Hello AIgeny"
    When the user reloads the page
    Then the chat shows only the initial greeting
