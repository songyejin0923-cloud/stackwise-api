package com.yejin.stackwiseapi.exception;

import java.time.LocalDateTime;

public record ErrorResponse(
    Integer code,
    String message,
    LocalDateTime timestamp
) {

}
