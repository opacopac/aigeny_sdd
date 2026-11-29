# AIgeny – Implementation Plan: LLM Integration

Scope: step 2 of the [vision](../../spec/VISION.md). The echo bot is replaced by Claude Sonnet 5.5 via Spring AI ([UC-001](../../spec/use-cases/UC-001-chat-with-aigeny.md) steps 5-7, BR-2, BR-8..BR-11, exception flow 6b), and the user's Anthropic API key is configured in the browser ([UC-003](../../spec/use-cases/UC-003-configure-llm-api-key.md)). Builds on [clear chat](../20261129-1.2.0_clear-chat/IMPLEMENTATION-PLAN.md). Status: spec done, implementation open.

References: [UC-001](../../spec/use-cases/UC-001-chat-with-aigeny.md), [UC-003](../../spec/use-cases/UC-003-configure-llm-api-key.md), [ARCHITECTURE](../../spec/ARCHITECTURE.md), [API model](../../spec/API-MODEL.puml), [UI mockup](../../spec/UI-MOCKUP.md).

## Open Points to Settle First
- Max output tokens is 10000 with a 60 s timeout (decided; verify in the T-091 smoke test).
- ✅ Spring AI 1.1.8 (the 2.x line targets Spring Boot 4; this project uses 3.5.8) and the model id `claude-sonnet-5-5` (T-081/T-082).

## Tasks

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-080 | ✅ Spec: UC-003, UC-001 changes, ARCHITECTURE, API-MODEL, COMPONENTS, DOMAIN-MODEL, DEPLOYMENT, UI-MOCKUP.md. Then settle the open points above and update the spec accordingly | – | Documents consistent, open points resolved |
| T-081 | ✅ Penpot: settings panel component (expanded and collapsed, "API key saved" status, storage error), missing-key hint, "API key rejected" notice; rename boards from "Step 1: Echo bot" | T-080 | Mockup matches UC-001 and UC-003 |
| T-082 | ✅ Backend: add Spring AI Anthropic dependency; LLM properties (model, max tokens, timeout) with defaults from the spec | T-080 | Application starts, properties bound |
| T-083 | ✅ Backend: `ChatService.reply(messages, llmApiKey)`; `LlmChatService` maps `USER`/`AIGENY` to Spring AI messages (timestamps dropped), adds the fixed system prompt, builds the Anthropic client per request from the key | T-082 | Unit tests against a mocked Anthropic endpoint: mapping, system prompt, key used per request, token limit and timeout applied |
| T-084 | ✅ Backend: `ChatController` reads `X-Anthropic-Api-Key`; errors `401 UNAUTHORIZED` (header missing or blank, or provider 401/403), `502 UPSTREAM_ERROR` (provider error, rate limit, timeout), `400`, `500`; the key never appears in logs, error messages or stack traces | T-083 | Spring Boot tests for 200, 400, 401 (both causes), 502 (error and timeout), 500; a test asserts the key is absent from logs and error bodies |
| T-085 | ✅ Backend: remove `EchoChatService` (already no longer a bean since T-084) and the echo delay configuration; adjust affected tests | T-084 | No echo code left, `mvn verify` green for the backend |
| T-086 | ✅ Frontend (reworked after the Penpot update): sidebar card with rows "LLM" ("connected" + "Edit token", or "token missing" + "Set token") and "Model"; key dialog (masked field, Save, Cancel, Escape; "Remove key" when a key is saved), `localStorage` access under `aigeny.anthropicApiKey`, storage error message, buttons disabled while pending | T-080 | Jest tests: save, replace, remove, cancel, empty field, storage unavailable, disabled while pending |
| T-087 | ✅ Frontend: chat disabled and hint shown without a key; send the key in `X-Anthropic-Api-Key`; HTTP 401 shows "Your API key was rejected. Please check it in the settings.", all other failures the generic notice; replies rendered via `textContent` (plain text) | T-086, T-084 | Jest tests: no key, key header sent, 401, 400, 502, 500, network error, HTML in a reply is not rendered |
| T-088 | ✅ Frontend: strict Content-Security-Policy on the static resources | T-087 | Policy active, app works, no inline-script violations |
| T-089 | ✅ E2E: new `UC-003-configure-llm-api-key.feature` (first start without key, cancel, save, replace, remove, key persists after reload); extend `UC-001-chat-with-aigeny.feature`: stub `POST /api/chat` with `page.route` (success, 401, 502, 500, unreachable), assert the `X-Anthropic-Api-Key` header; remove the 3 s delay timeouts. No real LLM call | T-087 | Scenarios pass |
| T-090 | ✅ Docs and config: README and Dockerfile notes (outbound HTTPS to Anthropic, no key in the image or config); re-check the spec against the implementation (UC-001 BR-2, BR-8..BR-11, UC-003 BR-1..BR-7) | T-085, T-088, T-089 | `mvn verify` green |
| T-091 | ✅ Optional manual smoke test with a real key | T-090 | A real reply is shown, a wrong key shows the rejected notice |

## Suggested Order

`T-080` → `T-081` ∥ (`T-082` → `T-083` → `T-084` → `T-085`) ∥ `T-086` → `T-087` → `T-088` → `T-089` → `T-090` → `T-091`
