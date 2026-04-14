package com.yejin.stackwiseapi.controller;

import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.dto.BookCreateRequest;
import com.yejin.stackwiseapi.dto.BookUpdateRequest;
import com.yejin.stackwiseapi.exception.custom.BookNotFoundException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/books")
public class BookController {

    private List<Book> books = new ArrayList<>();

    @PostMapping
    public Book addBook(
        @Valid @RequestBody BookCreateRequest request
    ) {
        System.out.println("POST /books 호출");
        System.out.println(request);

        Book newBook = request.toBook();
        books.add(newBook);

        return newBook;
    }

    @GetMapping
    public List<Book> books() {
        System.out.println("GET /books 호출");

        System.out.println(books);
        return books;
    }

    @GetMapping("/{index}")
    public Book book(
        @PathVariable int index
    ) {
        if (!books.isEmpty()) {
            return books.get(index);
        } else {
            log.error("해당 책은 없습니다.-{}", index);
            throw new BookNotFoundException("해당 책은 없습니다.");
        }
    }

    @PutMapping("/{index}")
    public Book updateBook(
        @PathVariable int index,
        @Valid @RequestBody BookUpdateRequest request
    ) {
        if (!books.isEmpty()) {
            Book targetBook = books.get(index);
            targetBook.setTitle(request.getTitle());
            targetBook.setPrice(request.getPrice());
            targetBook.setAuthor(request.getAuthor());
            targetBook.setIsbn(request.getIsbn());

            log.info("책 정보 업데이트 완료");

            return targetBook;
        } else {
            log.warn("해당 책은 없습니다-{}", index);

            throw new BookNotFoundException("해당 책은 없습니다.", 999);
        }
    }

    @PatchMapping("/{index}")
    public Book UpdateBook2(
        @PathVariable int index,
        @RequestParam String newTitle
    ) {
        if (!books.isEmpty()) {
            Book targetBook = books.get(index);
            targetBook.setTitle(newTitle);
            System.out.println("책 이름 업데이트 완료");

            return targetBook;
        } else {
            log.error("해당 책 이름은 없습니다.-{}", index);

            throw new BookNotFoundException("해당 책은 없습니다.", 999);
        }
    }

    @DeleteMapping("/{index}")
    public ResponseEntity<Void> deleteBook(@PathVariable int index) {
        if (!books.isEmpty()) {
            books.remove(index);

            log.info("책 삭제 완료: {}", index);

            return ResponseEntity.noContent().build();
        } else {
            log.warn("해당 책은 없습니다-{}", index);

            throw new BookNotFoundException("해당 책은 없습니다.");
        }
    }

}
