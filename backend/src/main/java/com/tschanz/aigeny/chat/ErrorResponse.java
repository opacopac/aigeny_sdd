package com.tschanz.aigeny.chat;

public record ErrorResponse(ErrorDto error) {

    public static ErrorResponse of(ErrorCode code, String message) {
        return new ErrorResponse(new ErrorDto(code, message));
    }
}
