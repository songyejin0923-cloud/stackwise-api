package com.yejin.stackwiseapi.exception.custom;

public class BookNotFoundException extends RuntimeException {

    private final int code;

    public BookNotFoundException(String message) {
        this(message, 404);
    }

    public BookNotFoundException(String message, int code) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }

}
