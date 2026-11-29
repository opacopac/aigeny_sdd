# AIgeny – Implementation Plan: Pending Tagline and Echo Delay

Scope: UC-001 BR-7 (sidebar tagline "AIgeny is thinking..." while a reply is pending) and BR-8 (3 second delay of the echo reply). Builds on [initial setup](../20261129-1.0.0_initial-setup/IMPLEMENTATION-PLAN.md). Status: all tasks done (T-060..T-063).

References: [UC-001](../../spec/use-cases/UC-001-chat-with-aigeny.md), [UI mockup](../../spec/UI-MOCKUP.md), [E2E feature](../../../e2e/src/test/resources/features/UC-001-chat-with-aigeny.feature).

## Tasks

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-060 | ✅ Backend: `EchoChatService` waits 3 seconds before returning the echo (delay configurable so tests can set it to 0) | T-022 | Unit test: reply equals the last user message and is returned after the delay; other tests run without delay |
| T-061 | ✅ Frontend: sidebar tagline shows "AIgeny is thinking..." while a reply is pending and returns to "Ready, Comrade." after reply or error | T-036 | Jest tests for send, success and error (400, 500, network) |
| T-062 | ✅ E2E: extend `UC-001-chat-with-aigeny.feature` and step definitions: tagline is "AIgeny is thinking..." while pending and "Ready, Comrade." after reply and after error; adjust timeouts to the 3 s delay | T-060, T-061, T-043 | Pending, main-flow and error scenarios pass |
| T-063 | ✅ Update the Penpot Pending board (tagline "AIgeny is thinking...") and re-check the spec against the implementation (BR-7, BR-8) | T-062 | Mockup matches UC-001; `mvn verify` green |

## Suggested Order

(`T-060` ∥ `T-061`) → `T-062` → `T-063`
