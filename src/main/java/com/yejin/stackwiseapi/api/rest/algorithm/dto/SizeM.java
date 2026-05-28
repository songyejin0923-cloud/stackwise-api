
package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SizeM(
    @NotNull @Positive Double w,
    @NotNull @Positive Double h,
    @NotNull @Positive Double d
) {
}
