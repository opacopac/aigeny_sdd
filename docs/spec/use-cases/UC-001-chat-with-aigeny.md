# UC-001: Chat with AIgeny

| | |
|---|---|
| **Primary actor** | User |
| **Scope** | AIgeny web application |
| **Goal** | Send a message to AIgeny and read its reply. |
| **Status** | Draft (step 2: LLM) |

## Preconditions
- The AIgeny web application is open in the user's browser.
- The backend is running.
- An Anthropic API key is saved (UC-003). Without it the user text input and the send button are disabled (UC-003 BR-3) and no message can be sent.

## Postconditions
- **Success:** the user's message and AIgeny's reply are shown in the chat window, below the initial greeting.
- **Failure:** the user's message stays visible, followed by the error notice in the chat. The conversation is kept.
- Nothing is persisted. The conversation is lost on page reload.

## Main Success Scenario
0. When the chat opens, the system shows the initial greeting from AIgeny (BR-4). The greeting is UI-only and not part of the conversation.
1. The user types a message into the multi-line user text input. Pressing Shift+Enter inserts a new line. The input accepts at most 4096 characters (BR-3).
2. The system enables the send button once the user text input contains non-whitespace text.
3. The user sends the message by pressing Enter in the user text input (BR-12) or by clicking the send button. Alternatively, the user can move the focus to the send button by pressing Tab and activate it from the keyboard.
4. The system shows the message in the chat window as a user message, preserving line breaks, and clears the user text input.
5. The system disables the user text input and the send button and shows a pending indicator (BR-5). It replaces the sidebar tagline "Ready, Comrade." with "AIgeny is thinking..." (BR-7). It sends the conversation, including the new message (without the greeting), to the backend together with the saved API key in the `X-Anthropic-Api-Key` header (BR-9).
6. The backend validates the request and calls the LLM with the system prompt (BR-10) and the full conversation (BR-2). It returns the LLM's reply text as the reply message. The call is bounded by a 60 second timeout and the reply by 10000 output tokens (BR-8).
7. The system shows the reply in the chat window as an AIgeny message, as plain text with line breaks preserved (BR-11), hides the pending indicator, restores the sidebar tagline "Ready, Comrade.", re-enables the user text input and moves the focus back to it. The send button stays disabled until the input contains text again.

## Alternative Flows
- **3a. The user text input is empty or whitespace-only:** the send button is disabled, so no message can be sent. Pressing Enter does nothing (BR-12).

## Exception Flows
- **5a / 6a. The backend is unreachable or returns an error (including HTTP 400, 502 and 500):** the system hides the pending indicator, restores the sidebar tagline "Ready, Comrade." and shows the error notice "Something went wrong. Please try again." in the chat window, regardless of the server's error text. The conversation is kept, the user text input and send button are re-enabled as in step 7, and the user can continue chatting. LLM failures and the 60 second timeout end up here (HTTP 502).
- **6b. The API key is missing or rejected (HTTP 401):** the backend answers 401 if the header is missing or blank, or if the LLM provider rejects the key. The system shows the error notice "Your API key was rejected. Please check it in the settings." instead of the generic notice. Everything else is as in 5a / 6a. The saved key is kept, and the user can replace it (UC-003).

## Business Rules
- BR-1: Messages are exchanged in order, and each user message is followed by at most one reply.
- BR-2: The full conversation (all user messages and AIgeny replies, without the greeting and error notices) is sent to the LLM with every request, so it has the complete context. Timestamps are not forwarded to the LLM.
- BR-3: A user message text has at most 4096 characters. The frontend limits the input accordingly and the backend rejects longer texts with HTTP 400.
- BR-4: The initial greeting is "Hi, I'm AIgeny. How can I help?". It is shown by the frontend as an AIgeny message, is not part of the conversation and is never sent to the backend.
- BR-5: While a reply is pending, no further message can be sent: the user text input and the send button are disabled and a pending indicator is shown. The "Clear chat" button (UC-002) is disabled as well.
- BR-6: The error notice is UI state, not a message. It is never sent to the backend.
- BR-7: The sidebar tagline is "Ready, Comrade." by default. While a reply is pending (BR-5) it is "AIgeny is thinking..." instead, and it returns to "Ready, Comrade." when the reply or the error notice is shown.
- BR-8: The LLM call uses at most 10000 output tokens and times out after 60 seconds. There is no artificial delay. A reply that is cut off by the token limit is shown as received.
- BR-9: The API key is read from the browser's local storage (UC-003) and sent only in the `X-Anthropic-Api-Key` header of `POST /api/chat`. The backend uses it for that one request and never stores or logs it.
- BR-10: The LLM receives a fixed system prompt: AIgeny is a helpful chatbot, answers concisely and replies in the language of the user's last message. The prompt is not configurable by the user.
- BR-11: Replies are shown as plain text. Markup in the reply is not interpreted or rendered (also no HTML), and line breaks are preserved.
- BR-12: Pressing Enter in the user text input sends the message exactly as activating the send button does, and inserts no new line. Shift+Enter inserts a new line. Enter does nothing while the input is empty or whitespace-only, while a reply is pending, while no API key is saved (all cases where the send button is disabled), and while an IME composition is active (so that confirming a composition does not send the message).

## UI Mockup

See [UI-MOCKUP.md](../UI-MOCKUP.md) (Penpot).

## Sequence Diagram

Source: [UC-001-chat-with-aigeny.puml](UC-001-chat-with-aigeny.puml)

## Open Questions
- Styling of the error notice and the pending indicator is designed in the mockup (Page 2).
