package com.tschanz.aigeny.chat;

/** The LLM call failed (provider error, rate limit, unreachable, timeout). Deliberately has no cause attached. */
public class UpstreamException extends RuntimeException {

    public UpstreamException(String message) {
        super(message);
    }
}
