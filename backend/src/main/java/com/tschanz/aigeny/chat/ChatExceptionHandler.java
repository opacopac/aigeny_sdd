package com.tschanz.aigeny.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Scoped to the chat controller so static resource handling (e.g. 404) is unaffected. */
@RestControllerAdvice(assignableTypes = ChatController.class)
public class ChatExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatExceptionHandler.class);

    @ExceptionHandler(InvalidRequestException.class)
    ResponseEntity<ErrorResponse> invalidRequest(InvalidRequestException e) {
        log.warn("Chat request failed: {} ({}: {})", ErrorCode.INVALID_REQUEST, e.getClass().getSimpleName(),
                e.getMessage());
        return badRequest(e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        // Parser messages can echo request content, so only the exception class is logged.
        log.warn("Chat request failed: {} ({})", ErrorCode.INVALID_REQUEST, e.getClass().getSimpleName());
        return badRequest("Request body is missing or malformed.");
    }

    @ExceptionHandler(UnauthorizedException.class)
    ResponseEntity<ErrorResponse> unauthorized(UnauthorizedException e) {
        log.warn("Chat request failed: {} ({}: {})", ErrorCode.UNAUTHORIZED, e.getClass().getSimpleName(),
                e.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponse.of(ErrorCode.UNAUTHORIZED, e.getMessage()));
    }

    @ExceptionHandler(UpstreamException.class)
    ResponseEntity<ErrorResponse> upstream(UpstreamException e) {
        log.warn("Chat request failed: {} ({}: {})", ErrorCode.UPSTREAM_ERROR, e.getClass().getSimpleName(),
                e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(ErrorResponse.of(ErrorCode.UPSTREAM_ERROR, "The LLM request failed."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> unexpected(Exception e) {
        log.error("Unexpected error while handling chat request", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(ErrorCode.INTERNAL_ERROR, "Internal server error."));
    }

    private static ResponseEntity<ErrorResponse> badRequest(String message) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_REQUEST, message));
    }
}
