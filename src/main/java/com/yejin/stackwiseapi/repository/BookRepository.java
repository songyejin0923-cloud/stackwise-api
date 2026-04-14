package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Book;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookRepository {

    Book save(Book book);

    List<Book> findAll();

    Book findByIndex(int index);

    boolean isEmpty();

    void deleteByIndex(int index);

}
