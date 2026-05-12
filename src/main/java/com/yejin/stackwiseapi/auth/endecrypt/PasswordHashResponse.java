package com.yejin.stackwiseapi.auth.endecrypt;

public record PasswordHashResponse(
    String hashedPassword,
    int strength,
    String message
) {
}
