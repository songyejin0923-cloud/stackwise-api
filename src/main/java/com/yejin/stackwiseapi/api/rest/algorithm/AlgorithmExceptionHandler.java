
package com.yejin.stackwiseapi.api.rest.algorithm;

import com.yejin.stackwiseapi.api.rest.algorithm.dto.AlgorithmResultResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;

@RestControllerAdvice
public class AlgorithmExceptionHandler {

    @ExceptionHandler(AlgorithmBadRequestException.class)
    public ResponseEntity<AlgorithmResultResponse> handleBadRequest(AlgorithmBadRequestException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(new AlgorithmResultResponse(
                "mca.algorithm.result.v1",
                e.getScenarioId(),
                e.getBatchId(),
                false,
                e.getErrorCode().name(),
                e.getMessage(),
                false,
                Collections.emptyList()
            ));
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MethodArgumentNotValidException.class,
        BindException.class
    })
    public ResponseEntity<AlgorithmResultResponse> handleInvalidRequest(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(new AlgorithmResultResponse(
                "mca.algorithm.result.v1",
                null,
                null,
                false,
                AlgorithmErrorCode.INVALID_REQUEST.name(),
                "Invalid JSON request",
                false,
                Collections.emptyList()
            ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<AlgorithmResultResponse> handleInternal(Exception e) {
        e.printStackTrace(); // 콘솔에 스택트레이스 출력

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new AlgorithmResultResponse(
                "mca.algorithm.result.v1",
                null,
                null,
                false,
                AlgorithmErrorCode.INTERNAL_ERROR.name(),
                e.getClass().getSimpleName() + ": " + e.getMessage(),
                true,
                Collections.emptyList()
            ));
    }

}
