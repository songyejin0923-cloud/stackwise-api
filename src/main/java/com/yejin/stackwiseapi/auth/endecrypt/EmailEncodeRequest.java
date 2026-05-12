package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.media.Schema;

public record EmailEncodeRequest(
    @Schema(example = "boki@example.com")
    String email
) {
}
