
package com.yejin.stackwiseapi.api.rest.algorithm.dto;

public record AlgorithmPlacementResponse(
    String boxId,
    int sequence,
    PositionDto position,
    RotationDto rotation
) {
}
