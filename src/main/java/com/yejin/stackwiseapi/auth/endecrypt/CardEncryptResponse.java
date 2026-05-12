package com.yejin.stackwiseapi.auth.endecrypt;

public record CardEncryptResponse(
    String encryptedCardNumber,
    String encoding,
    String message
) {
}
