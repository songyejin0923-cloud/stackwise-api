package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Book;

import java.util.List;

public interface BookRepository {

    Book save(Book Book);

    List<Book> findAll();

    Book findByIndex(int index);

    boolean isEmpty();

    void deleteByIndex(int index);

}
