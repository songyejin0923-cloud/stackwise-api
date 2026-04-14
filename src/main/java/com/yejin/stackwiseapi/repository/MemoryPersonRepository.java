package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Person;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class MemoryPersonRepository implements PersonRepository {

    private final List<Person> store = new ArrayList<>();

    @Override
    public Person save(Person person) {
        store.add(person);
        return person;
    }

    @Override
    public List<Person> findAll() {
        return store;
    }

    @Override
    public Person findByIndex(int index) {
        return store.get(index);
    }

    @Override
    public boolean isEmpty() {
        return store.isEmpty();
    }

    @Override
    public void deleteByIndex(int index) {
        store.remove(index);
    }

}
