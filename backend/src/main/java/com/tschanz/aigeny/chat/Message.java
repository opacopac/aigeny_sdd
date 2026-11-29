package com.tschanz.aigeny.chat;

import java.time.Instant;
import java.util.List;

public record Message(Sender sender, Instant timestamp, List<MessagePart> parts) {
}
