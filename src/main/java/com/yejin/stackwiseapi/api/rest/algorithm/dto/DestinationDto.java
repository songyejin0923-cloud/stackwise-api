
package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DestinationDto(
    String zoneId,
    String label
) {
}
