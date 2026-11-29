# AIgeny – Architecture

Scope: step 2 (LLM integration), as defined in [VISION.md](VISION.md). The design must leave room for the MCP step.

## Technology Stack

| Area | Choice |
|------|--------|
| Backend language | Java 21 (LTS) |
| Backend framework | Spring Boot |
| LLM integration | Spring AI 1.1.8 (`spring-ai-anthropic`, no auto-configured model), model Claude Sonnet 5.5 |
| Build tool | Maven (multi-module) |
| Frontend | HTML, CSS, TypeScript (vanilla, no framework), compiled with `tsc` |
| Unit tests | JUnit 5 + Spring Boot Test (backend), Jest (frontend) |
| Client–server communication | REST over HTTP (request/response) |
| Packaging and deployment | Docker container |
| E2E tests | Cucumber (Gherkin, BDD) with Playwright for Java, run by Cucumber-JVM |

## Overview

Domain model: [DOMAIN-MODEL.puml](DOMAIN-MODEL.puml)

AIgeny is a single deployable unit. The Spring Boot application serves the built static frontend and exposes a REST API. It is packaged as one Docker image.

```
Browser (HTML/CSS/TypeScript)
   |  HTTP: static assets + REST (JSON)
   v
Spring Boot application
   |- Static resources (compiled frontend)
   |- REST controller
   |- ChatService (LLM-backed)
   |       |  HTTPS
   |       v
   |   Anthropic API (Claude Sonnet 5.5)
```

## Components

Component diagram: [COMPONENTS.puml](COMPONENTS.puml)

### Frontend
- UI mockup (Penpot): [UI-MOCKUP.md](UI-MOCKUP.md)
- A single page with one chat window. The UI behaviour is defined in the use cases.
- The user text input is limited to 4096 characters, matching the backend validation.
- Greeting, error notice and the missing-key hint are UI state only and are never sent to the backend.
- TypeScript is compiled to JavaScript at build time. The output is bundled into the Spring Boot static resources.
- The conversation lives only in browser memory. Nothing is persisted, except the Anthropic API key (see below).
- **LLM settings card and API key (UC-003):** the sidebar card shows the status ("connected" / "token missing") with a "Set token" / "Edit token" button, and the model id (`claude-sonnet-5-5`). A key dialog saves, replaces or removes the user's Anthropic API key. The key is stored in `localStorage` under `aigeny.anthropicApiKey` and sent in the `X-Anthropic-Api-Key` header with every chat request. Without a key the chat input is disabled.
- Replies are rendered as plain text (set via `textContent`, never as HTML), so model output cannot inject markup.
- Calls the backend through `fetch`. A 401 response shows the "API key rejected" notice, every other failure the generic notice (UC-001).

### Backend
- **REST controller:** receives chat requests, reads the `X-Anthropic-Api-Key` header and returns replies.
- **Request log filter:** a servlet filter that logs one INFO entry per `/api/chat` request (see [Logging](#logging)). It also covers requests rejected before the controller.
- **ChatService:** an interface for producing a reply message from a conversation and an API key. The implementation (`LlmChatService`) maps the conversation to Spring AI messages (`USER` to user message, `AIGENY` to assistant message, timestamps dropped), adds the fixed system prompt and calls Claude Sonnet 5.5. The Anthropic client is created per request with the key from the header, so no key is ever held in server configuration or state. Spring AI's default retries (10 attempts with backoff) are switched off, so a timeout or a rejected key fails after one attempt.
- **LLM settings** (application properties `aigeny.llm.*`, overridable by environment): model `claude-sonnet-5-5` (the Anthropic model id), max output tokens 10000, timeout 60 seconds. The system prompt is a constant: AIgeny is a helpful chatbot that answers concisely and in the language of the user's last message.
- Stateless. The backend keeps no conversation state and no API key. The frontend owns the conversation and sends it in full with every request, so the LLM gets the complete context.
- The API key must never be logged, neither by the application nor in request logging, error messages or stack traces.
- **Logging:** the backend logs HTTP requests, LLM requests/responses and failures (see [Logging](#logging)).

## API

API model: [API-MODEL.puml](API-MODEL.puml)

`POST /api/chat`

Header: `X-Anthropic-Api-Key: <key>` (required). 

Request: the full conversation so far. The last message is the new user message. Error notices shown in the chat are UI state, not messages, and are never sent. The DTOs mirror the domain model (see [DOMAIN-MODEL.puml](DOMAIN-MODEL.puml)): a message has a sender (`USER` or `AIGENY`), an ISO-8601 timestamp and one or more message parts. Only the message part type `TEXT` is known; further types (for example images) can be added later in both requests and responses.
```json
{
  "messages": [
    { "sender": "USER",   "timestamp": "2026-11-29T14:00:00Z", "parts": [ { "type": "TEXT", "text": "hi" } ] },
    { "sender": "AIGENY", "timestamp": "2026-11-29T14:00:01Z", "parts": [ { "type": "TEXT", "text": "hi" } ] },
    { "sender": "USER",   "timestamp": "2026-11-29T14:00:30Z", "parts": [ { "type": "TEXT", "text": "hello" } ] }
  ]
}
```

Response: only the new reply message, containing the LLM's reply text.
```json
{
  "message": { "sender": "AIGENY", "timestamp": "2026-11-29T14:00:31Z", "parts": [ { "type": "TEXT", "text": "Hello! How can I help?" } ] }
}
```

### Validation and errors

The backend answers with `401 Unauthorized` if the `X-Anthropic-Api-Key` header is missing or blank, or if Anthropic rejects the key (HTTP 401/403 from the provider).

It answers with `400 Bad Request` if
- `messages` is missing or empty,
- the last message is not from `USER`,
- a message has no parts, or the text of the last user message is missing, blank or longer than 4096 characters.

It answers with `502 Bad Gateway` if the LLM call fails (provider error, rate limit, unreachable) or exceeds the 60 second timeout. Any other unexpected failure results in `500 Internal Server Error`. All errors use the same body (`ErrorResponse`) with `Content-Type: application/json`:
```json
{ "error": { "code": "INVALID_REQUEST", "message": "Text must not be blank." } }
```

| HTTP status | `error.code` | Meaning |
|-------------|--------------|---------|
| 400 | `INVALID_REQUEST` | The request violates the validation rules above. |
| 401 | `UNAUTHORIZED` | The API key is missing or was rejected by the LLM provider. |
| 502 | `UPSTREAM_ERROR` | The LLM call failed or timed out. |
| 500 | `INTERNAL_ERROR` | Unexpected server error. The message must not leak internals. |

`error.message` is a technical description for developers and logs. The frontend does not show it to the user (see UC-001). It must never contain the API key or raw provider responses that could echo it.

## Logging

The backend logs through SLF4J (Spring Boot's default Logback), as plain text lines to the console (stdout); the LLM entries carry the exchanged JSON as their payload. There is no log file. Log levels can be overridden through the standard `logging.level.*` properties or environment.

| Level | What is logged |
|-------|----------------|
| INFO | **HTTP request:** one entry per `/api/chat` request with method, path, status and duration in ms (no headers, no body). |
| INFO | **LLM request:** one entry per LLM call with the actual JSON body of the HTTP request sent to the Anthropic API, exactly as sent (model, max tokens, system prompt, all messages). Headers are not logged. |
| INFO | **LLM response:** one entry per LLM call with the actual JSON body of the Anthropic API's reply, exactly as received, and the call duration in ms. Only bodies of successful (2xx) replies are logged; for error replies only the HTTP status is logged, because an error body could echo the key. |
| WARN | Failures answered with 400, 401 or 502: error code and cause (exception class and message). |
| ERROR | Unexpected failures answered with 500, with the stack trace. |

Rules:
- Message content is logged in full at INFO, including text that may be personal or sensitive. This is accepted for the personal demo. Content is not truncated.
- The API key is never logged (see [Security Considerations](#security-considerations)). This includes the `X-Anthropic-Api-Key` header, exception messages and stack traces, and the Spring AI / HTTP client debug logging, which must stay off or be filtered.
- The conversation is logged per LLM call (inside the request JSON), so earlier messages repeat in every request entry, because the frontend resends them. The JSON is logged on a single line, without pretty-printing or truncation.
- Entries are not correlated by an ID.
- The frontend is unchanged and sends no logs to the backend.
- Tests: backend tests assert that the LLM request and response entries contain the exact JSON bodies exchanged with the (stubbed) Anthropic endpoint and that the API key does not appear in any log output.

## Security Considerations
- The API key lives in the browser's `localStorage`, so any script running on the page (XSS) and anyone with access to the browser profile can read it. This is accepted for the personal demo. Mitigations: plain-text rendering of replies, no third-party scripts, a strict Content-Security-Policy on the static resources.
- The key is transported in a header and must only be used over HTTPS outside local development, since it travels with every request.
- The backend does not store or log the key (but does log message content, see [Logging](#logging)), and does not forward it to anything but the Anthropic API.
- Step 3+ secrets (database, Jira, Bitbucket) must not follow this pattern: they belong on the server, in the environment.

## Extensibility
- **Streaming:** if needed later, introduce Server-Sent Events. The REST request/response contract may then be revisited.
- **Other providers:** `ChatService` is the seam for further implementations.
- **Step 3+ (MCP):** add integrations behind the service layer. Secrets and configuration must come from the environment and never be baked into the image.

## Build and Deployment

Deployment diagram: [DEPLOYMENT.puml](DEPLOYMENT.puml)

- Maven builds everything (see [Project Structure](#project-structure)).
- The frontend module compiles the TypeScript with `tsc` (no bundler) using `frontend-maven-plugin`, which runs npm inside the Maven build. The compiled output is packaged so that Spring Boot serves it as static resources.
- A Dockerfile produces a single image that runs the Spring Boot jar. It is a multi-stage build (Maven build stage, runtime stage on `eclipse-temurin:21-jre`). The application listens on port 8080, which the container exposes.
- Local development can run directly or via Docker.
- There is no CI for now. Build and tests are run locally.

## Project Structure

Multi-module Maven build:

| Module | Content |
|--------|---------|
| `backend` | Spring Boot application (Java 21): REST controller, `ChatService`, `LlmChatService`, DTOs. Depends on `frontend` to serve its output. |
| `frontend` | HTML, CSS and TypeScript sources, built with `tsc` via `frontend-maven-plugin`. Packaged as static resources (for example under `META-INF/resources`) that Spring Boot serves. |
| `e2e` | Cucumber-JVM feature files, step definitions and Playwright for Java tests. |

The groupId and base package are `com.tschanz.aigeny`. The backend is packaged by feature, so the chat feature lives in `com.tschanz.aigeny.chat` (controller, service and DTOs together). The Maven artifacts are `aigeny-parent`, `aigeny-backend`, `aigeny-frontend` and `aigeny-e2e`.

## Testing

### Unit and integration tests
- Backend: JUnit 5 with Spring Boot Test. The `LlmChatService` is tested against a mocked Anthropic endpoint (for example MockWebServer), never the real API.
- Frontend: Jest for TypeScript unit tests.

### E2E tests
- Scenarios are written in Gherkin (BDD), one feature file per use case, with at least one scenario per use case. They live in `e2e/src/test/resources/features` (for example [UC-001](../../e2e/src/test/resources/features/UC-001-chat-with-aigeny.feature)), which is their source of truth.
- Step definitions are written in Java with Cucumber-JVM in the `e2e` module. Playwright for Java drives a real browser against the running application. The tests run in the Maven build, using the same Java toolchain as the backend.
- Browser: Chromium only for now.
- The tests start the application (Spring Boot, serving the built frontend) and open it in a Playwright browser. They interact with the UI like a user: typing, pressing Tab and Enter, clicking.
- Backend failure scenarios (unreachable backend, error responses including 401 and 502) are simulated in the browser through Playwright request interception (`page.route`) on `POST /api/chat`. The same interception stubs successful replies, so E2E tests never call the real LLM and need no API key. The application needs no test-specific code. The key itself is entered through the key dialog (UC-003), and scenarios can assert the `X-Anthropic-Api-Key` header on the intercepted request.
- Each scenario uses a fresh browser context, so no conversation state leaks between scenarios.
- Scenario tags (`@UC-001`, `@main-flow`, `@exception-flow`, ...) allow running subsets and trace scenarios back to use case steps.

## Implementation Plan
Tasks for implementing this specification, one folder per iteration: [changes](../changes/). Folders are named `<date>-<software version>_<name>` (for example `20261129-1.0.0_initial-setup`). The initial setup is version 1.0.0, and each newer folder raises the minor number by 1 (1.1.0, 1.2.0, ...).

## Open Questions
- Parent POM details (dependency management, plugin versions).
