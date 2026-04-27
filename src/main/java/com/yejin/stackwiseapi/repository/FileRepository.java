package com.yejin.stackwiseapi.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public abstract class FileRepository<T> implements CrudRepository<T> {

    protected abstract Path getFilePath();

    protected abstract String toLine(T entity);

    protected abstract T fromLine(String line);

    @Override
    public T save(T entity) {
        try {
            String line = toLine(entity);
            Files.writeString(getFilePath(), line + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return entity;
        } catch (IOException e) {
            throw new RuntimeException("파일 저장 실패", e);
        }
    }

    @Override
    public List<T> findAll() {
        try {
            if (!Files.exists(getFilePath())) {
                return new ArrayList<>();
            }
            List<String> lines = Files.readAllLines(getFilePath());
            List<T> entities = new ArrayList<>();
            for (String line : lines) {
                if (!line.isBlank()) {
                    entities.add(fromLine(line));
                }
            }
            return entities;
        } catch (IOException e) {
            throw new RuntimeException("파일 읽기 실패", e);
        }
    }

    @Override
    public T findByIndex(int index) {
        return findAll().get(index);
    }

    @Override
    public boolean isEmpty() {
        return findAll().isEmpty();
    }

    @Override
    public void deleteByIndex(int index) {
        try {
            List<T> entities = findAll();
            entities.remove(index);

            List<String> lines = new ArrayList<>();
            for (T entity : entities) {
                lines.add(toLine(entity));
            }
            Files.write(getFilePath(), lines);
        } catch (IOException e) {
            throw new RuntimeException("파일 삭제 실패", e);
        }
    }
}
