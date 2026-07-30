package com.example.kyc.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

public record ApiErrorResponse(
        int status,
        String code,
        String message,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        Map<String, String> fieldErrors
) {
    public ApiErrorResponse(int status, String code, String message) {
        this(status, code, message, null);
    }
}
