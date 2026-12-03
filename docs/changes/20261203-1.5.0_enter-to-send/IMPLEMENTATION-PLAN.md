# AIgeny – Implementation Plan: Enter to Send

Scope: send a chat message with the Enter key as defined in [UC-001](../../spec/use-cases/UC-001-chat-with-aigeny.md) (step 1, step 3, 3a, BR-12). Enter sends, Shift+Enter inserts a new line. Frontend and E2E only, no backend or API change. Builds on [logging](../20261129-1.4.0_logging/IMPLEMENTATION-PLAN.md). Status: all tasks done except the optional manual check (T-115).

References: [UC-001](../../spec/use-cases/UC-001-chat-with-aigeny.md), [UC-001 sequence diagram](../../spec/use-cases/UC-001-chat-with-aigeny.puml), [UC-002](../../spec/use-cases/UC-002-clear-chat.md).

## Tasks

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-110 | ✅ Spec: UC-001 step 1, step 3, alternative flow 3a and new BR-12; sequence diagram; E2E wording in ARCHITECTURE.md | – | Documents consistent |
| T-111 | ✅ Frontend: `keydown` handler on the user text input in `chat-app.ts`. Enter without Shift sends via the existing `send()` and calls `preventDefault()` (no new line). Shift+Enter keeps the default (new line). Enter is ignored (no send, no new line) while the send button is disabled (empty or whitespace-only input, reply pending, no API key) and while an IME composition is active (`event.isComposing`) | T-110 | ✅ Jest tests: Enter sends and clears the input; Shift+Enter sends nothing and adds no preventDefault; Enter with empty or whitespace-only input, while pending, without key and during composition sends nothing; Enter sends the same request as the click |
| T-112 | ✅ E2E: update `UC-001-chat-with-aigeny.feature` and steps. Replace "Enter inserts a new line and does not send the message" with "Enter sends the message". Add "Shift+Enter inserts a new line" (new step "the user presses Shift+Enter"). Multi-line scenario (BR-2) and the whitespace-only scenario (3a) use Shift+Enter or expect no effect from Enter. Keep the Tab scenario (focus the send button and activate it with the keyboard) | T-111 | ✅ Scenarios pass |
| T-113 | ✅ E2E: check the other features for Enter in the user text input (the UC-002 Tab scenario and the UC-003 "Enter in the key field" scenario are unaffected, verify only). Adapt the "the user presses Enter" step if its meaning in UC-001 changed | T-112 | ✅ No scenario depends on the old behavior |
| T-114 | ✅ Docs and version: README note if it mentions how to send; set the project version to 1.5.0 (poms, `package.json`, `package-lock.json`, README jar name); re-check the spec against the implementation (UC-001 BR-12) | T-111..T-113 | ✅ `mvn verify` green |
| T-115 | Optional manual check in the browser: Enter sends, Shift+Enter adds a line, Enter on an empty input and while a reply is pending does nothing, IME composition confirmed with Enter does not send | T-114 | Behavior as specified |

## Suggested Order

`T-111` → `T-112` → `T-113` → `T-114` → `T-115`

## Definition of Done (per task)
- Tests added and passing; no unrelated changes.
- The Tab-to-send-button route still works.
