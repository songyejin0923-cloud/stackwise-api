package com.yejin.stackwiseapi.controller;

import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.dto.BookCreateRequest;
import com.yejin.stackwiseapi.dto.BookUpdateRequest;
import com.yejin.stackwiseapi.exception.custom.BookNotFoundException;
import com.yejin.stackwiseapi.repository.BookRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name="Book", description = "책 관리 API")
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/books")
public class BookController {

    private final BookRepository bookRepository;

    @Operation(summary = "책 등록", description = "새로운 책을 등록합니다.")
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

    @Operation(summary = "책 목록 조회", description = "등록된 모든 책 목록을 조회합니다.")
    @GetMapping
    public List<Book> bookRepository() {
        System.out.println("GET /bookRepository 호출");

        System.out.println(bookRepository);
        return bookRepository.findAll();
    }

    @Operation(summary = "책 단권 조회", description = "인덱스로 특정 책을 조회합니다.")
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

    @Operation(summary = "책 전체 정보 수정", description = "인덱스로 특정 책의 모든 정보를 수정합니다.")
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

    @Operation(summary = "책 제목 수정", description = "인덱스로 특정 책의 제목만 수정합니다.")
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

    @Operation(summary = "책 삭제", description = "인덱스로 특정 책을 삭제합니다.")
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
