package com.yejin.stackwiseapi.service;


import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.exception.custom.BookNotFoundException;
import com.yejin.stackwiseapi.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookService {
    private final BookRepository bookRepository;

    public Book save(Book book) {
        log.info("책 등록: {}", book);
        return bookRepository.save(book);
    }

    public List<Book> findAll() {
        log.debug("전체 책 조회");
        return bookRepository.findAll();
    }

    public Book findByIndex(int index) {
        if (bookRepository.isEmpty()) {
            log.warn("해당 책은 없습니다.-{}", index);
            throw new BookNotFoundException("해당 책은 없습니다.");
        }
        return bookRepository.findByIndex(index);
    }

    public Book update(int index, Book updateData) {
        if (bookRepository.isEmpty()) {
            log.warn("해당 책은 없습니다-{}", index);
            throw new BookNotFoundException("해당 책은 없습니다.");
        }

        Book targetBook = bookRepository.findByIndex(index);
        targetBook.setTitle(updateData.getTitle());
        targetBook.setAuthor(updateData.getAuthor());
        targetBook.setPrice(updateData.getPrice());
        targetBook.setIsbn(updateData.getIsbn());

        log.info("책 정보 업데이트 완료: {}", targetBook);
        return targetBook;
    }

    public Book updateTitle(int index, String newTitle) {
        if (bookRepository.isEmpty()) {
            log.warn("해당 책은 없습니다-{}", index);
            throw new BookNotFoundException("해당 책은 없습니다.");
        }

        Book targetBook = bookRepository.findByIndex(index);
        if (newTitle != null && !newTitle.isEmpty()) {
            targetBook.setTitle(newTitle);
        }

        log.info("책 제목 업데이트 완료: {}", targetBook.getTitle());
        return targetBook;
    }

    public void deleteByIndex(int index) {
        if (bookRepository.isEmpty()) {
            log.warn("해당 책은 없습니다-{}", index);
            throw new BookNotFoundException("해당 책은 없습니다.");
        }

        bookRepository.deleteByIndex(index);
        log.info("책 삭제 완료: {}", index);
    }
}
