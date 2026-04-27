package com.yejin.stackwiseapi.controller;

import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.dto.BookCreateRequest;
import com.yejin.stackwiseapi.dto.BookUpdateRequest;
import com.yejin.stackwiseapi.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Book", description = "책 관리 API")
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    @Operation(summary = "책 등록", description = "새로운 책을 등록합니다.")
    @PostMapping
    public Book addBook(
        @Valid @RequestBody BookCreateRequest request
    ) {
        return bookService.save(request.toBook());
    }

    @Operation(summary = "책 목록 조회", description = "등록된 모든 책 목록을 조회합니다.")
    @GetMapping
    public List<Book> bookService() {
        return bookService.findAll();
    }

    @Operation(summary = "책 단권 조회", description = "인덱스로 특정 책을 조회합니다.")
    @GetMapping("/{index}")
    public Book book(
        @PathVariable int index
    ) {
        return bookService.findByIndex(index);
    }

    @Operation(summary = "책 전체 정보 수정", description = "인덱스로 특정 책의 모든 정보를 수정합니다.")
    @PutMapping("/{index}")
    public Book updateBook(
        @PathVariable int index,
        @Valid @RequestBody BookUpdateRequest request
    ) {
        return bookService.update(index, request.toBook());
    }

    @Operation(summary = "책 제목 수정", description = "인덱스로 특정 책의 제목만 수정합니다.")
    @PatchMapping("/{index}")
    public Book updateTitle(
        @PathVariable int index,
        @RequestParam String newTitle
    ) {
        return bookService.updateTitle(index, newTitle);
    }

    @Operation(summary = "책 삭제", description = "인덱스로 특정 책을 삭제합니다.")
    @DeleteMapping("/{index}")
    public ResponseEntity<Void> deleteBook(@PathVariable int index) {
        bookService.deleteByIndex(index);
        return ResponseEntity.noContent().build();
    }

}
