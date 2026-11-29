# AIgeny

Chat assistant, step 2: replies from Claude Sonnet 5.5 (`claude-sonnet-5-5`) via Spring AI. Specification and plan live in [docs/spec/](docs/spec/ARCHITECTURE.md) (implementation plans per iteration in [docs/changes/](docs/changes/)).

## Prerequisites

- JDK 21 or newer
- Maven 3.9+
- Node.js is downloaded automatically by the build (`frontend-maven-plugin`)

## Build

```
mvn clean package
```

Runs the frontend build (`tsc`) and tests, then packages the Spring Boot jar in `backend/target`.

## Run

```
java -jar backend/target/aigeny-backend-1.4.0-exec.jar
```

The app is then served at http://localhost:8080.

## Anthropic API key

Each user enters their own Anthropic API key in the app (sidebar, "Set token"). The key is kept only in the browser's local storage and sent per request in the `X-Anthropic-Api-Key` header. The server does not store it, and it is not part of the configuration or the Docker image. Without a key the chat is disabled.

The backend needs outbound HTTPS access to `https://api.anthropic.com`. Model, token limit, timeout and base URL are set in `backend/src/main/resources/application.properties` (`aigeny.llm.*`) and can be overridden as usual, e.g. `--aigeny.llm.timeout=30s`.

Serve the app over HTTPS (or on localhost), because the key travels in a request header.

## Logging

The backend logs plain text to stdout (`docker logs <container>` in Docker). At INFO it writes one entry per `/api/chat` request (method, path, status, duration), and per LLM call the **JSON bodies exchanged with the Anthropic API**, exactly as sent and received (system prompt, full conversation, reply; error replies are logged by status only). Message content may therefore be personal or sensitive and ends up in the logs. Failures are logged as WARN (400, 401, 502) or ERROR (500). The API key is never logged. Levels can be changed as usual, e.g. `--logging.level.com.tschanz.aigeny=WARN`. Do not enable debug logging for Spring AI or the HTTP client, as it may write request headers.

## Docker

```
docker build -t aigeny .
docker run -p 8080:8080 aigeny
```

The image contains no API key; the container needs outbound HTTPS access to Anthropic.

## Modules

| Module | Content |
|--------|---------|
| `frontend` | HTML, CSS, TypeScript (Jest tests) |
| `backend` | Spring Boot app serving the frontend and the REST API |
| `e2e` | Cucumber + Playwright end-to-end tests |
