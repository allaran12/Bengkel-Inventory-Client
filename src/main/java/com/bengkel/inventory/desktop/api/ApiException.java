package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.FieldErrorDetail;
import java.util.List;

public class ApiException extends RuntimeException {

    private final int status;
    private final String code;
    private final List<FieldErrorDetail> errors;

    public ApiException(int status, String code, String message, List<FieldErrorDetail> errors) {
        super(message);
        this.status = status;
        this.code = code;
        this.errors = errors == null ? List.of() : List.copyOf(errors);
    }

    public ApiException(String code, String message, Throwable cause) {
        super(message, cause);
        this.status = 0;
        this.code = code;
        this.errors = List.of();
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public List<FieldErrorDetail> errors() {
        return errors;
    }
}
