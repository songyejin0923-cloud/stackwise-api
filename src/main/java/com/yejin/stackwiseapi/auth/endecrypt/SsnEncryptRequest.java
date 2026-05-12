package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.media.Schema;

public record SsnEncryptRequest(
    @Schema(description = "주민등록번호", example = "900101-1234567")
    String ssn
) {
}
