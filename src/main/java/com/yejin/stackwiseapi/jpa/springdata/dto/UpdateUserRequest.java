package com.yejin.stackwiseapi.jpa.springdata.dto;

public record UpdateUserRequest(
    String name,
    Integer age
) {
}
