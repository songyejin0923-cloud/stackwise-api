
package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AlgorithmBoxDto(
    @NotBlank String boxId,
    String sourceOrderId,
    String productId,
    String productName,
    String algorithmBoxType,
    @NotNull @Valid SizeM sizeM,
    @Valid DestinationDto destination
) {
}
