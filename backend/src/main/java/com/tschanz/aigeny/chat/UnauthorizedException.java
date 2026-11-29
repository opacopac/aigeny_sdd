package com.tschanz.aigeny.chat;

/** The API key is missing or the LLM provider rejected it. Carries no key and no provider detail. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
