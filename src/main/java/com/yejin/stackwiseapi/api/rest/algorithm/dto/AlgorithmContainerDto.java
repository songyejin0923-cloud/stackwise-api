
package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AlgorithmContainerDto(
    @NotBlank String origin,
    @NotNull @Valid SizeM sizeM
) {
}
