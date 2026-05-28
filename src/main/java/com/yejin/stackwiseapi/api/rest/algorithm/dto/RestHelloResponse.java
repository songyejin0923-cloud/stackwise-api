package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import java.time.LocalDateTime;

public record RestHelloResponse(String message, LocalDateTime serverTime) {
}
