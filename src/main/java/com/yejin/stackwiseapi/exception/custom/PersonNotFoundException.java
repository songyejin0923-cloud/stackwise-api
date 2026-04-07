package com.yejin.stackwiseapi.exception.custom;

public class PersonNotFoundException extends RuntimeException {

    private final int code;

    public PersonNotFoundException(String message) {
        this(message, 404);
    }

    public PersonNotFoundException(String message, int code) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }

}
