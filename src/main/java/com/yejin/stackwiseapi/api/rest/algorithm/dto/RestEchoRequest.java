package com.yejin.stackwiseapi.api.rest.algorithm.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record RestEchoRequest(@Schema(example = "hello world") String message) {
}
