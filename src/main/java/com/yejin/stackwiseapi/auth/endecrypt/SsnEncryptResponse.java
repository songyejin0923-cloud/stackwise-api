package com.yejin.stackwiseapi.auth.endecrypt;

public record SsnEncryptResponse(
    String encryptedSsn,
    String encoding,
    String message
) {
}
