package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Person;

import java.util.List;

public interface PersonRepository {

    Person save(Person person);

    List<Person> findAll();

    Person findByIndex(int index);

    boolean isEmpty();

    void deleteByIndex(int index);

}
