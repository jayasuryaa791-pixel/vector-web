package com.vector.service;

/** The request was invalid. */
public class ValidationException extends ServiceException {
    public ValidationException(String code, String message) {
        super(code, message);
    }
}
