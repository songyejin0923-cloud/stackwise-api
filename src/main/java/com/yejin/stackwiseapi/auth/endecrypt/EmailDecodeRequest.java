package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.media.Schema;

public record EmailDecodeRequest(
    @Schema(description = "Base64로 인코딩된 이메일")
    String encodedEmail
) {
}
