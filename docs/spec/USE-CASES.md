# AIgeny – Use Case Overview

Scope: step 2 (LLM integration). See [VISION.md](VISION.md).

## Diagram

Source: [USE-CASES.puml](USE-CASES.puml)

## Use Case Index

| ID | Name | Primary Actor | Description |
|----|------|---------------|-------------|
| [UC-001](use-cases/UC-001-chat-with-aigeny.md) | Chat with AIgeny | User | The user sends a message and receives AIgeny's reply. |
| [UC-002](use-cases/UC-002-clear-chat.md) | Clear chat | User | The user discards the current conversation and starts a new one. |
| [UC-003](use-cases/UC-003-configure-llm-api-key.md) | Configure LLM API key | User | The user saves, replaces or removes their Anthropic API key, which enables chatting. |

## Conventions
- Use case IDs are unique and sequential (`UC-001`, `UC-002`, ...) and are never reused.
- Each use case has its own file in `docs/spec/use-cases/`, named `UC-NNN-<kebab-case-name>.md`, with its sequence diagram next to it as `UC-NNN-<kebab-case-name>.puml`.
- Every new use case is added to the diagram and the index above.
