package com.laporeon.javoid.exceptions;

public class GupyException extends RuntimeException {
    public GupyException(String message) {
        super(message);
    }

    public GupyException(String message, Throwable cause) {
        super(message, cause);
    }
}
