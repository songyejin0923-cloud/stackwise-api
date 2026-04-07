package com.yejin.stackwiseapi.data;

import lombok.*;

import java.util.Objects;

@AllArgsConstructor
@Getter
@Setter
@ToString
@NoArgsConstructor
@Builder
public class Person {

    private String name = "송예진";

    private Integer age;

    private Double height;

    private  Gender gender;

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Person person = (Person) o;
        return Objects.equals(name, person.name) && Objects.equals(age, person.age) && Objects.equals(height, person.height) && gender == person.gender;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, age, height, gender);
    }
}
