package com.yejin.stackwiseapi.repository;

import java.util.List;

public interface CrudRepository<T> {

    T save(T entity);

    List<T> findAll();

    T findByIndex(int index);

    boolean isEmpty();

    void deleteByIndex(int index);
}
