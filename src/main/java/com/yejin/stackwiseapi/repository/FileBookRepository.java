package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Book;

import java.nio.file.Path;

public class FileBookRepository extends FileRepository<Book> implements BookRepository {

    private final Path filePath = Path.of("data/books.txt");

    @Override
    protected Path getFilePath() {
        return filePath;
    }

    @Override
    protected String toLine(Book book) {
        return String.format("\"%s\",\"%s\",%s,\"%s\"",
            book.getTitle(),
            book.getAuthor(),
            book.getPrice(),
            book.getIsbn() != null ? book.getIsbn() : "");
    }

    @Override
    protected Book fromLine(String line) {
        String[] parts = line.split(",");

        String title = parts[0].replace("\"", "");
        String author = parts[1].replace("\"", "");
        Integer price = parts[2].equals("null") ? null : Integer.parseInt(parts[2]);
        String isbn = parts[3].replace("\"", "");
        isbn = isbn.isEmpty() ? null : isbn;

        return new Book(title, author, price, isbn);
    }

}
