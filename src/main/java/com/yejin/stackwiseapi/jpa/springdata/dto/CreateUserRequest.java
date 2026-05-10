package com.yejin.stackwiseapi.jpa.springdata.dto;

public record CreateUserRequest(
    String name,
    String email,
    Integer age
) {
}
