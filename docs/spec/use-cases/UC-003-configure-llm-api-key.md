# UC-003: Configure LLM API key

| | |
|---|---|
| **Primary actor** | User |
| **Scope** | AIgeny web application |
| **Goal** | Provide the Anthropic API key that AIgeny uses to call the LLM. |
| **Status** | Draft (step 2: LLM) |

## Preconditions
- The AIgeny web application is open in the user's browser.
- No reply is pending (BR-6).

## Postconditions
- **Success (save):** the key is stored in the browser's local storage under the name `aigeny.anthropicApiKey`. The chat is enabled (UC-001).
- The conversation is not affected. The backend is not called and never stores the key.

## Main Success Scenario
0. When the page opens, the system reads the key from local storage. The sidebar card has the rows "LLM" and "Model". The Model row always shows the model name. If no key is found, the LLM row shows "token missing" in red and a button "Set token", the user text input and the send button are disabled and the chat shows the hint of BR-3. If a key is found, the LLM row shows "connected" in green and a button "Edit token" (the key itself is never displayed).
1. The user activates "Set token". The system opens the key dialog with an empty, masked key field.
2. The user types or pastes the API key. The system enables the "Save" button once the field contains non-whitespace text.
3. The user activates "Save" (click, or Enter in the field).
4. The system stores the trimmed key in local storage, clears the key field, closes the dialog, shows "connected" and "Edit token" in the LLM row, enables the user text input (the send button follows the rules of UC-001), and moves the focus to the user text input.

## Alternative Flows
- **1a. The user activates "Cancel" (or presses Escape):** the dialog closes, the field is cleared and nothing is stored.
- **0a. A key is already saved:** the user activates "Edit token". The dialog opens with an empty field and the additional button "Remove key". Entering a key and saving (steps 2-4) replaces the saved key.
- **0b. "Remove key":** the system deletes the key from local storage, closes the dialog, shows "token missing" and "Set token", disables the user text input and the send button, and shows the hint of BR-3. The conversation stays visible.
- **2a. The key field is empty or whitespace-only:** "Save" is disabled. "Remove key" stays available.

## Exception Flows
- **4b. Local storage is unavailable or full** (for example blocked by the browser): the system shows the message "The key could not be saved in this browser." in the dialog, which stays open. The chat stays disabled.
- **4c. A saved key is later rejected by the backend or LLM provider (UC-001 6b):** the key stays saved. The user replaces it with "Edit token" (0a).

## Business Rules
- BR-1: The key is stored only in the browser's local storage and is sent only to the AIgeny backend, in the `X-Anthropic-Api-Key` header of `POST /api/chat` (UC-001 BR-9). It is never sent anywhere else, never part of the request body and never logged.
- BR-2: The key is not validated when saved. A wrong key is detected by the first chat request (UC-001 6b).
- BR-3: While no key is saved, the user text input and the send button are disabled and the chat shows the hint "Enter your Anthropic API key in the settings to start chatting." as UI state (not a message, never sent to the backend). The hint disappears when a key is saved.
- BR-4: The key field is masked (`type="password"`) and the key is never shown again after saving.
- BR-5: Local storage is per browser and origin. Clearing the chat (UC-002) does not remove the key.
- BR-6: While a reply is pending (UC-001 BR-5) the "Set token", "Edit token", "Save" and "Remove key" buttons are disabled, so the key cannot change mid-request.
- BR-7: The "Clear chat" button (UC-002) works independently of the key.

## UI Mockup

See [UI-MOCKUP.md](../UI-MOCKUP.md) (Penpot).

## Sequence Diagram

Source: [UC-003-configure-llm-api-key.puml](UC-003-configure-llm-api-key.puml)

## Open Questions
- A key held in local storage is readable by any script on the page (XSS) and by anyone using the same browser profile. Accepted for this personal demo (see ARCHITECTURE.md).

