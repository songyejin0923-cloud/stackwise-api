package com.yejin.stackwiseapi.data;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Objects;

@AllArgsConstructor
@Getter
@ToString
@NoArgsConstructor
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
