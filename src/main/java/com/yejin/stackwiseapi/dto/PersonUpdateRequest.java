package com.yejin.stackwiseapi.dto;

import com.yejin.stackwiseapi.data.Gender;
import com.yejin.stackwiseapi.data.Person;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@AllArgsConstructor
@Getter
@ToString
public class PersonUpdateRequest {

    @NotBlank(message = "이름은 필수 입력 항목입니다.")
    private String name;

    @Positive(message = "나이는 음수일 수 없습니다.")
    private Integer age;

    @Positive(message = "키는 음수일 수 없습니다.")
    private Double height;

    private Gender gender;

    public Person toPerson() {
        return new Person(name, age, height, gender);
    }

}
