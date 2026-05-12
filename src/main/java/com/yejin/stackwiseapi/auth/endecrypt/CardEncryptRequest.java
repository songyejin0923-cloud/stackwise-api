package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.media.Schema;

public record CardEncryptRequest(
    @Schema(description = "카드번호", example = "1234-5678-9012-3456")
    String cardNumber
) {
}
