package com.vector.service;

/** A failure the caller can act on, with a stable machine-readable code. Carries no HTTP details. */
public abstract class ServiceException extends RuntimeException {
    private final String code;

    protected ServiceException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
