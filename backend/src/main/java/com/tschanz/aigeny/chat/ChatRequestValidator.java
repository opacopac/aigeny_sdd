package com.tschanz.aigeny.chat;

import java.util.List;

/** Validation rules of ARCHITECTURE.md ("Validation and errors"). */
final class ChatRequestValidator {

    static final int MAX_TEXT_LENGTH = 4096;

    private ChatRequestValidator() {
    }

    static void validate(ChatRequest request) {
        if (request == null || request.messages() == null || request.messages().isEmpty()) {
            throw new InvalidRequestException("Messages must not be empty.");
        }
        List<MessageDto> messages = request.messages();
        for (MessageDto message : messages) {
            if (message == null || message.sender() == null || message.timestamp() == null) {
                throw new InvalidRequestException("Each message needs a sender and a timestamp.");
            }
            if (message.parts() == null || message.parts().isEmpty()) {
                throw new InvalidRequestException("Each message needs at least one part.");
            }
            for (MessagePartDto part : message.parts()) {
                if (part == null || part.type() == null) {
                    throw new InvalidRequestException("Each part needs a type.");
                }
            }
        }
        MessageDto last = messages.get(messages.size() - 1);
        if (last.sender() != Sender.USER) {
            throw new InvalidRequestException("The last message must be from USER.");
        }
        for (MessagePartDto part : last.parts()) {
            String text = part.text();
            if (text == null || text.isBlank()) {
                throw new InvalidRequestException("Text must not be blank.");
            }
            if (text.length() > MAX_TEXT_LENGTH) {
                throw new InvalidRequestException("Text must not be longer than " + MAX_TEXT_LENGTH + " characters.");
            }
        }
    }
}
