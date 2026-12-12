package com.stockpulse.service;

/**
 * Business-level exception carrying an HTTP status code and user-safe message.
 */
public class ServiceException extends RuntimeException {

    private final int statusCode;

    public ServiceException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
