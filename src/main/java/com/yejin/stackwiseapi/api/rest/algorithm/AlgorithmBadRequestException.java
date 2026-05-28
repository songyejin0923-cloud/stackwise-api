
package com.yejin.stackwiseapi.api.rest.algorithm;

import lombok.Getter;

@Getter
public class AlgorithmBadRequestException extends RuntimeException {
    private final AlgorithmErrorCode errorCode;
    private final String scenarioId;
    private final String batchId;

    public AlgorithmBadRequestException(AlgorithmErrorCode errorCode, String message,
                                        String scenarioId, String batchId) {
        super(message);
        this.errorCode = errorCode;
        this.scenarioId = scenarioId;
        this.batchId = batchId;
    }
}
