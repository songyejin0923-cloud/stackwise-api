
package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AlgorithmScenarioRequest(
    @NotBlank String schema,
    @NotBlank String scenarioId,
    @NotBlank String batchId,
    @NotNull @Valid AlgorithmContainerDto container,
    @NotEmpty List<@Valid AlgorithmBoxDto> boxes
) {
}
