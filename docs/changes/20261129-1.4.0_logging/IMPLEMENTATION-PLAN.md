# AIgeny – Implementation Plan: Logging

Scope: backend logging as defined in [ARCHITECTURE – Logging](../../spec/ARCHITECTURE.md#logging): HTTP request log, LLM request/response log at INFO, failure logs, and the guarantee that the API key is never logged. Backend only, no API or frontend change. Builds on [LLM integration](../20261129-1.3.0_llm-integration/IMPLEMENTATION-PLAN.md). Status: all tasks done.

References: [ARCHITECTURE](../../spec/ARCHITECTURE.md), [COMPONENTS](../../spec/COMPONENTS.puml), [UC-001](../../spec/use-cases/UC-001-chat-with-aigeny.md).

## Open Points to Settle First
- ✅ Spec follow-up (T-100): COMPONENTS.puml and DEPLOYMENT.puml now show the logging parts.
- ✅ The HTTP request entry is written by a servlet filter (like `SecurityHeadersFilter`), so it also covers requests rejected before the controller (400, 401).
- The LLM entries live in `LlmChatService`; the failure entries in `ChatExceptionHandler`. A failure must be logged once only.

## Tasks

| ID | Task | Depends on | Done when |
|----|------|-----------|-----------|
| T-100 | ✅ Spec: check COMPONENTS.puml and the other diagrams against the Logging section and add the logging parts where useful | – | Documents consistent |
| T-101 | ✅ Backend: logging configuration. Plain text to stdout (Spring Boot default Logback, no file, no JSON); default level INFO for `com.tschanz.aigeny`; Spring AI and HTTP client loggers kept at INFO or above so no request headers are written | T-100 | Application starts, log output is plain text on stdout |
| T-102 | ✅ Backend: HTTP request log filter. One INFO entry per `/api/chat` request after completion: method, path, status, duration in ms. No headers, no body | T-101 | ✅ Test: entry written for 200 and for a rejected request (400/401), contains no header or body content |
| T-103 | ✅ Backend: LLM request/response log. A `ClientHttpRequestInterceptor` (`LlmExchangeLogger`) on the Anthropic REST client logs the actual JSON request body at INFO before the call and the actual JSON response body with the duration in ms after it (2xx only; error replies: status only). No headers, no truncation, no pretty-printing | T-101 | ✅ Test (log capture, stubbed Anthropic endpoint): entries contain the exact bodies exchanged; error body not logged |
| T-104 | ✅ Backend: failure logs in `ChatExceptionHandler`. WARN for 400, 401 and 502 with error code and cause (exception class and message); ERROR with stack trace for 500; each failure logged once | T-101 | ✅ Tests per status: level and content as specified |
| T-105 | ✅ Backend: API key safety. Make sure the key is absent from all log output, including exception messages and stack traces of provider failures | T-102, T-103, T-104 | Test: run success and failure scenarios (401 from provider, 502, 500) with a recognizable key and assert it appears in no captured log line |
| T-106 | ✅ Docs and version: README note on logging (stdout, how to change levels, content is logged); set the project version to 1.4.0 (poms, `package.json`, `package-lock.json`, README jar name); re-check the spec against the implementation | T-102..T-105 | `mvn verify` green |
| T-107 | ✅ Optional manual check with `docker run` and a real key: log lines visible in `docker logs`, key absent | T-106 | ✅ Entries as specified |

## Suggested Order

`T-100` → `T-101` → (`T-102` ∥ `T-103` ∥ `T-104`) → `T-105` → `T-106` → `T-107`

## Definition of Done (per task)
- Tests added and passing; no unrelated changes.
- The API key never appears in any log output.
