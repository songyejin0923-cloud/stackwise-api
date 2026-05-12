package com.yejin.stackwiseapi.api.rest.dto;

import java.time.LocalDateTime;

public record RestHelloResponse(String message, LocalDateTime serverTime) {
}
