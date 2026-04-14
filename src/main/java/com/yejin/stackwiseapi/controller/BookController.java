package com.yejin.stackwiseapi.controller;

import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.dto.BookCreateRequest;
import com.yejin.stackwiseapi.dto.BookUpdateRequest;
import com.yejin.stackwiseapi.exception.custom.BookNotFoundException;
import com.yejin.stackwiseapi.repository.BookRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/bookRepository")
public class BookController {

    private final BookRepository bookRepository;

    @PostMapping
    public Book addBook(
        @Valid @RequestBody BookCreateRequest request
    ) {
        System.out.println("POST /bookRepository 호출");
        System.out.println(request);

        Book newBook = request.toBook();
        bookRepository.save(newBook);

        return newBook;
    }

    @GetMapping
    public List<Book> bookRepository() {
        System.out.println("GET /bookRepository 호출");

        System.out.println(bookRepository);
        return bookRepository.findAll();
    }

    @GetMapping("/{index}")
    public Book book(
        @PathVariable int index
    ) {
        if (!bookRepository.isEmpty()) {
            return bookRepository.findByIndex(index);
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
        if (!bookRepository.isEmpty()) {
            Book targetBook = bookRepository.findByIndex(index);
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
        if (!bookRepository.isEmpty()) {
            Book targetBook = bookRepository.findByIndex(index);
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
        if (!bookRepository.isEmpty()) {
            bookRepository.deleteByIndex(index);

            log.info("책 삭제 완료: {}", index);

            return ResponseEntity.noContent().build();
        } else {
            log.warn("해당 책은 없습니다-{}", index);

            throw new BookNotFoundException("해당 책은 없습니다.");
        }
    }

}
