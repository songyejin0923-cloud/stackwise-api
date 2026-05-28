
package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import java.util.List;

public record AlgorithmResultResponse(
    String schema,
    String scenarioId,
    String batchId,
    boolean success,
    String errorCode,
    String message,
    Boolean retryable,
    List<AlgorithmPlacementResponse> placements
) {
}
