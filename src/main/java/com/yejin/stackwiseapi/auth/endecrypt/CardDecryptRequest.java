package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.media.Schema;

public record CardDecryptRequest(
    @Schema(description = "암호화된 카드번호 (Base64)")
    String encryptedCardNumber
) {
}
