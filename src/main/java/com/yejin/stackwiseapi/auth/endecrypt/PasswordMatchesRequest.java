package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.media.Schema;

public record PasswordMatchesRequest(
    @Schema(example = "P@ssw0rd!123")
    String rawPassword
) {
}
