package com.tschanz.aigeny.chat;

import java.time.Instant;
import java.util.List;

public record MessageDto(Sender sender, Instant timestamp, List<MessagePartDto> parts) {
}
