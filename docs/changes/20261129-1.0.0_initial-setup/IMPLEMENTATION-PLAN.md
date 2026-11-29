# AIgeny – Implementation Plan: Initial Setup (Step 1: Echo Bot)

Scope: implement everything specified in `docs/spec/` (UC-001, API, architecture, E2E tests). Status: all tasks done (T-001..T-005, T-010..T-013, T-020..T-025, T-030..T-036, T-040..T-043, T-050..T-052).

References: [ARCHITECTURE](../../spec/ARCHITECTURE.md), [UC-001](../../spec/use-cases/UC-001-chat-with-aigeny.md), [API model](../../spec/API-MODEL.puml), [Domain model](../../spec/DOMAIN-MODEL.puml), [UI mockup](../../spec/UI-MOCKUP.md), [E2E feature](../../../e2e/src/test/resources/features/UC-001-chat-with-aigeny.feature).

## Approach

- Vertical, spec-first: contract (API) → backend → frontend → E2E → packaging.
- Each task is small, verifiable and traces to a spec element.
- Backend and frontend can be built in parallel once the API contract (T-010) is fixed.

## Phases and Tasks

### Phase 0 – Resolve open questions (blockers)

| ID | Task | Done when |
|----|------|-----------|
| T-001 | ✅ Decided: max length 4096, input/send disabled + pending indicator while pending, error notice "Something went wrong. Please try again." | Decisions written into UC-001 and the feature file |
| T-002 | ✅ Decided: `ErrorResponse {error:{code,message}}`, 400 `INVALID_REQUEST`, 500 `INTERNAL_ERROR` | Documented in ARCHITECTURE and API-MODEL |
| T-003 | ✅ Decided: port 8080, base image `eclipse-temurin:21-jre` | Recorded in ARCHITECTURE / DEPLOYMENT |
| T-004 | ✅ Decided: greeting "Hi, I'm AIgeny. How can I help?", UI-only. Error and pending states added to the Penpot mockup | UC-001 and UI-MOCKUP updated; Penpot design extended |
| T-005 | ✅ "text area" → "user text input"; `.puml` convention in USE-CASES.md; VISION open questions updated | Docs consistent |

### Phase 1 – Project skeleton

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-010 | ✅ Create multi-module Maven project: `aigeny-parent`, `aigeny-backend`, `aigeny-frontend`, `aigeny-e2e` (Java 21, groupId/base package `com.tschanz.aigeny`) | T-003 | `mvn -q validate` passes |
| T-011 | ✅ Configure `frontend-maven-plugin` (Node + `tsc`) and package output as static resources in `META-INF/resources` | T-010 | `mvn package` produces JS in the jar |
| T-012 | ✅ Set up Jest + TypeScript config in the frontend module | T-011 | `npm test` runs an empty suite |
| T-013 | ✅ Add `.gitignore`, README with build/run instructions | T-010 | Fresh clone builds |

### Phase 2 – Backend (`com.tschanz.aigeny.chat`)

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-020 | ✅ Domain: `Sender`, `Message`, `MessagePart`, `MessagePartType`, `Conversation` per DOMAIN-MODEL | T-010 | Compiles, mirrors diagram |
| T-021 | ✅ DTOs: `ChatRequest`, `ChatResponse`, `MessageDto`, `MessagePartDto`, `ErrorResponse`, `ErrorDto`, `ErrorCode` + mapping to domain | T-020, T-002 | JSON (de)serialization unit tests |
| T-022 | ✅ `ChatService` interface and `EchoChatService` (returns AIGENY message echoing the last user message, line breaks preserved) | T-020 | Unit tests incl. multi-line |
| T-023 | ✅ `ChatController` `POST /api/chat`, request validation (non-empty, last message from USER, non-blank text, max 4096 chars) | T-021, T-022 | `@WebMvcTest` happy path + 400 cases |
| T-024 | ✅ Global exception handler → `ErrorResponse` (400 `INVALID_REQUEST`, 500 `INTERNAL_ERROR`) | T-023 | Tests for 400 / 500 |
| T-025 | ✅ Static resource serving of frontend and index page at `/` | T-011 | `@SpringBootTest` fetches `/` |

### Phase 3 – Frontend

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-030 | ✅ HTML/CSS layout from Penpot mockup (header, chat area, input, send button, initial greeting) | T-004, T-011 | Visually matches mockup |
| T-031 | ✅ TS types mirroring API DTOs | T-021 | Compiles |
| T-032 | ✅ In-memory conversation state (frontend-owned, greeting excluded) and rendering of messages incl. greeting (preserve line breaks) | T-031 | Jest tests |
| T-033 | ✅ Input behaviour: multi-line user text input (max 4096 chars), Enter = newline, Tab → send button, send disabled for empty/whitespace | T-030 | Jest/DOM tests |
| T-034 | ✅ API client: send full conversation, append reply | T-032 | Jest tests with mocked `fetch` |
| T-035 | ✅ Error handling: show UI-only notice "Something went wrong. Please try again." for network errors, 400 and 500; keep conversation, re-enable input | T-034, T-001 | Jest tests |
| T-036 | ✅ Pending state (disable input and send, show indicator), re-enable and focus input after reply/error, auto-scroll | T-034 | Manual + tests |

### Phase 4 – E2E tests (`aigeny-e2e`)

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-040 | ✅ Set up Cucumber-JVM + Playwright for Java (Chromium, fresh context per scenario), start app via Spring Boot | T-025 | Smoke scenario passes |
| T-041 | ✅ Move feature file to `e2e/src/test/resources/features`; adjust to decisions from T-001/T-004 | T-001 | Feature file in place |
| T-042 | ✅ Implement step definitions and page object (user text input, send button, message list) | T-040, T-033 | All main-flow scenarios pass |
| T-043 | ✅ Implement error, pending and 400/500 scenarios via `page.route` interception of `/api/chat` | T-042, T-035, T-036 | Error and pending scenarios pass |

### Phase 5 – Packaging and release

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-050 | ✅ Dockerfile (multi-stage, `eclipse-temurin:21-jre` runtime, port 8080) per DEPLOYMENT | T-025 | `docker run -p 8080:8080` serves the app |
| T-051 | ✅ Full build: `mvn verify` runs unit + E2E tests | T-043 | Green build (26 backend + 16 E2E tests) |
| T-052 | ✅ Spec-vs-implementation review: walk UC-001 flows, BRs and feature file; update docs where reality differs | T-051, T-050 | Checklist complete (all flows and BR-1..BR-6 covered by tests; no doc deviations) |

## Suggested Order

`T-001..T-005` → `T-010..T-013` → (`T-020..T-025` ∥ `T-030..T-036`) → `T-040..T-043` → `T-050..T-052`

## Definition of Done (per task)

- Implementation matches the referenced spec; deviations are fed back into the docs.
- Tests added and passing; no unrelated changes.

## Out of Scope (later steps)

LLM integration (step 2), MCP servers (step 3+), persistence, authentication, CI.
