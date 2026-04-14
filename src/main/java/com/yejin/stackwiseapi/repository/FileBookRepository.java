package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.data.Person;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class FileBookRepository implements BookRepository {

    private final Path filePath = Path.of("data/books.txt");

    @Override
    public Book save(Book book) {
        try {
            String line = toLine(book);
            Files.writeString(filePath, line + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return book;
        } catch (IOException e) {
            throw new RuntimeException("파일 저장 실패", e);
        }
    }

    @Override
    public List<Book> findAll() {
        try {
            if (!Files.exists(filePath)) {
                return new ArrayList<>();
            }
            List<String> lines = Files.readAllLines(filePath);
            List<Book> books = new ArrayList<>();
            for (String line : lines) {
                if (!line.isBlank()) {
                    books.add(fromLine(line));
                }
            }
            return books;
        } catch (IOException e) {
            throw new RuntimeException("파일 읽기 실패", e);
        }
    }

    @Override
    public Book findByIndex(int index) {
        return findAll().get(index);
    }

    @Override
    public boolean isEmpty() {
        return findAll().isEmpty();
    }

    @Override
    public void deleteByIndex(int index) {
        try {
            List<Book> books = findAll();
            books.remove(index);

            List<String> lines = new ArrayList<>();
            for (Book book : books) {
                lines.add(toLine(book));
            }
            Files.write(filePath, lines);
        } catch (IOException e) {
            throw new RuntimeException("파일 삭제 실패", e);
        }
    }

    private String toLine(Book book) {
        return String.format("\"%s\",%s,%s,\"%s\"",
            book.getTitle(),
            book.getAuthor(),
            book.getPrice(),
            book.getIsbn() != null ? book.getIsbn() : "");
    }

    private Book fromLine(String line) {
        String[] parts = line.split(",");

        String title = parts[0].replace("\"", "");
        String author = parts[1].replace("\"", "");
        Integer price = parts[2].equals("null") ? null : Integer.parseInt(parts[2]);
        String isbn = parts[3].replace("\"", "");
        isbn = isbn.isEmpty() ? null : isbn;

        return Book.builder()
            .title(title)
            .author(author)
            .price(price)
            .isbn(isbn)
            .build();
    }
}
