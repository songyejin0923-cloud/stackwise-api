package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.media.Schema;

public record SsnDecryptRequest(
    @Schema(description = "암호화된 주민등록번호 (Hex)")
    String encryptedSsn
) {
}
