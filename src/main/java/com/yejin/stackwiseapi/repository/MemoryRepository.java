package com.yejin.stackwiseapi.repository;

import java.util.ArrayList;
import java.util.List;

public abstract class MemoryRepository<T> implements CrudRepository<T> {

    protected final List<T> store = new ArrayList<>();

    @Override
    public T save(T entity) {
        store.add(entity);
        return entity;
    }

    @Override
    public List<T> findAll() {
        return store;
    }

    @Override
    public T findByIndex(int index) {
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
