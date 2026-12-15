package com.vector.service;

/** Something requested does not exist. */
public class NotFoundException extends ServiceException {
    public NotFoundException(String code, String message) {
        super(code, message);
    }
}
