package com.tschanz.aigeny.chat;

public interface ChatService {

    /**
     * Produces the next AIGENY message for the given conversation.
     *
     * @param llmApiKey the user's LLM API key; used for this call only, never stored or logged
     */
    Message reply(Conversation conversation, String llmApiKey);
}
