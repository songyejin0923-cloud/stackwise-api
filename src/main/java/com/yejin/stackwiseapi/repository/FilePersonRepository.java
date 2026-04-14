package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Gender;
import com.yejin.stackwiseapi.data.Person;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class FilePersonRepository implements PersonRepository {

    private final Path filePath = Path.of("data/persons.txt");

    @Override
    public Person save(Person person) {
        try {
            String line = toLine(person);
            Files.writeString(filePath, line + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return person;
        } catch (IOException e) {
            throw new RuntimeException("파일 저장 실패", e);
        }
    }

    @Override
    public List<Person> findAll() {
        try {
            if (!Files.exists(filePath)) {
                return new ArrayList<>();
            }
            List<String> lines = Files.readAllLines(filePath);
            List<Person> persons = new ArrayList<>();
            for (String line : lines) {
                if (!line.isBlank()) {
                    persons.add(fromLine(line));
                }
            }
            return persons;
        } catch (IOException e) {
            throw new RuntimeException("파일 읽기 실패", e);
        }
    }

    @Override
    public Person findByIndex(int index) {
        return findAll().get(index);
    }

    @Override
    public boolean isEmpty() {
        return findAll().isEmpty();
    }

    @Override
    public void deleteByIndex(int index) {
        try {
            List<Person> persons = findAll();
            persons.remove(index);

            List<String> lines = new ArrayList<>();
            for (Person person : persons) {
                lines.add(toLine(person));
            }
            Files.write(filePath, lines);
        } catch (IOException e) {
            throw new RuntimeException("파일 삭제 실패", e);
        }
    }

    private String toLine(Person person) {
        return String.format("\"%s\",%s,%s,\"%s\"",
            person.getName(),
            person.getAge(),
            person.getHeight(),
            person.getGender() != null ? person.getGender().name() : "");

    }

    private Person fromLine(String line) {
        String[] parts = line.split(",");

        String name = parts[0].replace("\"", "");
        Integer age = parts[1].equals("null") ? null : Integer.parseInt(parts[1]);
        Double height = parts[2].equals("null") ? null : Double.parseDouble(parts[2]);
        String genderStr = parts[3].replace("\"", "");
        Gender gender = genderStr.isEmpty() ? null : Gender.valueOf(genderStr);

//        return new Person(name, age, height,gender);
        return Person.builder()
            .name(name)
            .age(age)
            .height(height)
            .gender(gender)
            .build();
    }

}
