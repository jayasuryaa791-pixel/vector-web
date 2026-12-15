package com.vector.service;

/** The caller is not allowed to do this. */
public class UnauthorizedException extends ServiceException {
    public UnauthorizedException(String code, String message) {
        super(code, message);
    }
}
