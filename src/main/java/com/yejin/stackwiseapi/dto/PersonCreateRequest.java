package com.yejin.stackwiseapi.dto;

import com.yejin.stackwiseapi.data.Gender;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@AllArgsConstructor
@Getter
@ToString
public class PersonCreateRequest {

    private String name;

    private Integer age;

    private Double height;

    private Gender gender;

}
