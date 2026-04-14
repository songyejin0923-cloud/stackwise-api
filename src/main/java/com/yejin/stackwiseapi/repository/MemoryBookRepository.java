package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Book;

import java.util.ArrayList;
import java.util.List;

public class MemoryBookRepository implements BookRepository {

    private final List<Book> store = new ArrayList<>();

    @Override
    public Book save(Book book) {
        store.add(book);
        return book;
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
