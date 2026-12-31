package com.zingme.online.common.exception;

public record ErrorResponse(
        String message,
        String error,
        int statusCode
) {}
