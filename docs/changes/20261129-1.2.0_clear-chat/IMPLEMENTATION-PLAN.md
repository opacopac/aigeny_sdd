# AIgeny – Implementation Plan: Clear Chat

Scope: [UC-002 Clear chat](../../spec/use-cases/UC-002-clear-chat.md). Builds on [pending tagline and echo delay](../20261129-1.1.0_pending-tagline-echo-delay/IMPLEMENTATION-PLAN.md). Frontend only, no backend or API change. Status: spec and mockup done, implemented.

References: [UC-002](../../spec/use-cases/UC-002-clear-chat.md), [UI mockup](../../spec/UI-MOCKUP.md).

## Tasks

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-070 | ✅ Spec: add UC-002 (description, sequence diagram), update use case overview and diagram, UI-MOCKUP.md | – | Documents consistent |
| T-071 | ✅ Penpot: `Clear chat button` component in the input area (below the text input, left-aligned), dimmed on the Pending board | – | Mockup matches UC-002 |
| T-072 | ✅ Frontend: "Clear chat" button in the input area; resets conversation, error notice and input to the initial greeting; disabled while pending or when the conversation is empty; focus moves to the input | T-070 | Jest tests: clear after replies, clear after error, disabled while pending, disabled when empty, no backend call |
| T-073 | ✅ E2E: new `UC-002-clear-chat.feature` (clear after a message, button disabled initially and while pending, next message starts a new conversation) | T-072 | ✅ Scenarios pass |
| T-074 | ✅ Re-check spec against implementation (UC-002 BR-1..BR-4) | T-073 | ✅ `mvn verify` green |

## Suggested Order

`T-072` → `T-073` → `T-074`
