package com.tschanz.aigeny.chat;

import java.util.List;

public record ChatRequest(List<MessageDto> messages) {
}
