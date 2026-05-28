package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import java.time.LocalDateTime;

public record RestEchoResponse(String requestMessage, String responseMessage, LocalDateTime serverTime) {
}
