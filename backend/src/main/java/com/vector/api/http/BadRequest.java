package com.vector.api.http;

/** A request problem detected at the HTTP layer (bad JSON, wrong type, unknown field). */
public class BadRequest extends RuntimeException {
    private final int status;
    private final String code;

    public BadRequest(String code, String message) {
        this(400, code, message);
    }

    public BadRequest(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }
}
