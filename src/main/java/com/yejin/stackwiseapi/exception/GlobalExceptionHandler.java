package com.yejin.stackwiseapi.exception;

import com.yejin.stackwiseapi.exception.custom.PersonNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PersonNotFoundException.class)
    public ErrorResponse handlePersonNotFoundException(PersonNotFoundException e) {
        return new ErrorResponse(e.getCode(), e.getMessage(), LocalDateTime.now());
    }

    @ExceptionHandler(RuntimeException.class)
    public ErrorResponse handleRuntimeException(RuntimeException e) {
        return new ErrorResponse(400, e.getMessage(), LocalDateTime.now());
    }

}
