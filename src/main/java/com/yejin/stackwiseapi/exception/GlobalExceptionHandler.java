package com.yejin.stackwiseapi.exception;

import com.yejin.stackwiseapi.exception.custom.BookNotFoundException;
import com.yejin.stackwiseapi.exception.custom.PersonNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PersonNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePersonNotFoundException(PersonNotFoundException e) {
        return ResponseEntity.status(e.getCode()).body(new ErrorResponse(e.getCode(), e.getMessage(), LocalDateTime.now()));
    }

    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleBookNotFoundException(BookNotFoundException e) {
        return ResponseEntity.status(e.getCode()).body(new com.yejin.stackwiseapi.exception.ErrorResponse(e.getCode(), e.getMessage(), LocalDateTime.now()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException e){
        String message = e.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ":" + error.getDefaultMessage())
            .findFirst()
            .orElse("유효성 검증에 실패했습니다.");

        return ResponseEntity.badRequest().body(new ErrorResponse(400, message, LocalDateTime.now()));
    }

    @ExceptionHandler(RuntimeException.class)
    public ErrorResponse handleRuntimeException(RuntimeException e) {
        return new ErrorResponse(400, e.getMessage(), LocalDateTime.now());
    }
}
