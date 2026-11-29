# AIgeny – UI Mockup

The GUI mockup is designed in Penpot. It is the visual reference for the frontend. This document points to it and does not copy it, so the design in Penpot stays the single source of truth.

| | |
|---|---|
| **Tool** | Penpot |
| **File** | Mock-Chat |
| **Page** | Page 1 (main flow), Page 2 (error and pending states), Components (reusable parts) |
| **Board** | `AIgeny – Chat (Step 2: LLM)` (Page 1); on Page 2: `… – Error`, `… – Pending`, `… – No key`, `… – Key dialog`, `… – Edit token`, `… – Key rejected` (all 1440 × 900) |

## Covered use cases
- [UC-001 Chat with AIgeny](use-cases/UC-001-chat-with-aigeny.md)
- [UC-002 Clear chat](use-cases/UC-002-clear-chat.md)
- [UC-003 Configure LLM API key](use-cases/UC-003-configure-llm-api-key.md)

## Screen elements (Step 2)
- **Header:** logo, brand name "AIgeny" and a status indicator ("Ready").
- **Sidebar:** avatar, name and tagline ("Ready, Comrade."), and below it a small card with two rows (UC-003). Row 1: "LLM", a status and a button. With a key saved the status is "connected" in green and the button is "Edit token"; without a key it is "token missing" in red and the button is "Set token" (outlined red). Row 2: "Model" and the technical model id `claude-sonnet-5-5`. The status stays left, the button and the model id are right-aligned to the same edge. "Set token" opens the **key dialog** (modal with overlay): title "Anthropic API key", a masked field, "Cancel" and "Save". "Edit token" opens the variant `Key dialog / Replace`, which also has "Remove key". The dialog shows "The key could not be saved in this browser." if local storage fails. The buttons are disabled while a reply is pending (UC-003 BR-6).
- **Missing-key hint:** "Enter your Anthropic API key in the settings to start chatting." shown in the chat while no key is saved (UC-003 BR-3). The user text input and the send button are disabled then.
- **Chat area:** a message list with AIgeny messages on the left and user messages on the right. Replies are plain text, line breaks are preserved. The list starts with the initial greeting "Hi, I'm AIgeny. How can I help?" (UI-only, see UC-001 BR-4).
- **Input area (152 px high):** a multi-line user text input (max 4096 characters) with a placeholder and a "Send" button.
- **Error notice:** shows "Something went wrong. Please try again." in the chat (UC-001 5a/6a). For a missing or rejected key (HTTP 401) it shows "Your API key was rejected. Please check it in the settings." (UC-001 6b), styled like the generic notice.
- **Pending state:** while a reply is pending, the user text input and the send button are disabled, a pending indicator is shown (UC-001 BR-5) and the sidebar tagline reads "AIgeny is thinking..." instead of "Ready, Comrade." (UC-001 BR-7). The reply can take several seconds, since a real LLM answers.

- **Clear chat button:** an outlined button "Clear chat" in the input area, below the user text input and left-aligned. This row is reserved for further actions later. It is disabled (dimmed) while a reply is pending (UC-002 BR-1) and when the conversation is empty (UC-002 BR-4).

## Reusable components
The `Components` page holds the Penpot components that Page 1 and Page 2 use as instances: `Header`, `Avatar` (the red eye), `Sidebar` (variant property `LLM status` = `configured` / `not configured`), `Message/AIgeny`, `Message/User`, `Input area`, `Send button` (variants `State=enabled` / `State=disabled`), `Key dialog`, `Key dialog / Replace`, `Clear chat button` (nested in `Input area`; the disabled state is shown as an opacity override of 40 % on the Pending board). States such as the focused input, the disabled send button and different message texts are overrides on the instances. New screens should reuse these components.

## Notes
- **Open:** the storage-error state of the dialog is not drawn yet.
- The mockup is the visual reference. The use cases and the architecture define the behaviour. If they differ, the use cases win.
- The error case (Page 2, left board) shows the error notice, the focused user text input and the disabled send button. The pending state (Page 2, right board `… – Pending`) shows the pending indicator (three dots in an AIgeny-style bubble), the dimmed, disabled user text input and the disabled send button.
