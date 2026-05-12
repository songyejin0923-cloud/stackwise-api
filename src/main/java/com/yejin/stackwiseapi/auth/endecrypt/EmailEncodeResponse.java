package com.yejin.stackwiseapi.auth.endecrypt;

public record EmailEncodeResponse(
    String email,
    String encodedEmail,
    String message
) {
}
