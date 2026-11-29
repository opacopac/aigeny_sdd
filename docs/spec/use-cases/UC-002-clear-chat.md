# UC-002: Clear chat

| | |
|---|---|
| **Primary actor** | User |
| **Scope** | AIgeny web application |
| **Goal** | Discard the current conversation and start a new one. |
| **Status** | Draft (step 2: LLM) |

## Preconditions
- The AIgeny web application is open in the user's browser.
- No reply is pending (BR-1).

## Postconditions
- **Success:** the chat window shows only the initial greeting (UC-001 BR-4). The conversation, a visible error notice and the content of the user text input are discarded. The next message starts a new conversation.
- Nothing is persisted and the backend is not called.

## Main Success Scenario
1. The user activates the "Clear chat" button below the user text input (click, or keyboard activation while it has focus).
2. The system removes all user messages, AIgeny replies and the error notice from the chat window and clears the user text input.
3. The system shows only the initial greeting from AIgeny, resets the send button to disabled (empty input) and moves the focus to the user text input.

## Alternative Flows
- **1a. The conversation is empty** (only the initial greeting is shown, no error notice): the "Clear chat" button is disabled, so nothing happens.

## Exception Flows
- **1b. A reply is pending:** the "Clear chat" button is disabled (BR-1). The user can clear the chat once the reply or the error notice is shown.

## Business Rules
- BR-1: While a reply is pending (UC-001 BR-5) the "Clear chat" button is disabled, so a late reply can never appear in a cleared chat.
- BR-2: Clearing the chat is a pure frontend action. No request is sent to the backend, since the backend is stateless and receives the full conversation with every message.
- BR-3: There is no confirmation dialog and no undo. A cleared conversation cannot be restored.
- BR-4: The "Clear chat" button is enabled when at least one user message, AIgeny reply or error notice is shown and no reply is pending. Text typed into the user text input alone does not enable it.
- BR-5: The keyboard focus order is: user text input, send button, "Clear chat" button. Disabled buttons are skipped, so with an empty input a single Tab from the input reaches the "Clear chat" button (if enabled).

## UI Mockup

See [UI-MOCKUP.md](../UI-MOCKUP.md) (Penpot).

## Sequence Diagram

Source: [UC-002-clear-chat.puml](UC-002-clear-chat.puml)

## Open Questions
- None.
