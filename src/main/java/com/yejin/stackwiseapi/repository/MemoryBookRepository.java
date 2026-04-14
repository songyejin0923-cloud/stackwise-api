package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Book;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class MemoryBookRepository implements BookRepository {

    private final List<Book> store = new ArrayList<>();

    @Override
    public Book save(Book Book) {
        store.add(Book);
        return Book;
    }

    @Override
    public List<Book> findAll() {
        return store;
    }

    @Override
    public Book findByIndex(int index) {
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
