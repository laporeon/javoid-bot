package com.laporeon.javoid.exceptions;

public class TmdbException extends RuntimeException {
    public TmdbException(String message) {
        super(message);
    }

    public TmdbException(String message, Throwable cause) {
        super(message, cause);
    }
}
