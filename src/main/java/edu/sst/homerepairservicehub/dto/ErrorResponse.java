package edu.sst.homerepairservicehub.dto;

import java.util.Collections;
import java.util.Map;

public record ErrorResponse(
        int status,
        String message,
        String path,
        Map<String, String> errors
) {
    public ErrorResponse(int status, String message, String path, Map<String, String> errors) {
        this.status = status;
        this.message = message;
        this.path = path;
        this.errors = errors != null ? errors : Collections.emptyMap();
    }
}
