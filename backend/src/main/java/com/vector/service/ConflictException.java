package com.vector.service;

/** The request conflicts with the current state. */
public class ConflictException extends ServiceException {
    public ConflictException(String code, String message) {
        super(code, message);
    }
}
