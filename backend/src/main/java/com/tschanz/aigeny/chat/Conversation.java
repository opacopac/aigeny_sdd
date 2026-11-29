package com.tschanz.aigeny.chat;

import java.util.List;

/** Exists only for the duration of a request; the backend is stateless. */
public record Conversation(List<Message> messages) {
}
