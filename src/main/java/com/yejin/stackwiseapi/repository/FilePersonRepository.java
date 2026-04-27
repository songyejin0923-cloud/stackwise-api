package com.yejin.stackwiseapi.repository;

import com.yejin.stackwiseapi.data.Gender;
import com.yejin.stackwiseapi.data.Person;

import java.nio.file.Path;

public class FilePersonRepository extends FileRepository<Person> implements PersonRepository {

    private final Path filePath = Path.of("data/persons.txt");

    @Override
    protected Path getFilePath() {
        return filePath;
    }

    @Override
    protected String toLine(Person person) {
        return String.format("\"%s\",%s,%s,\"%s\"",
            person.getName(),
            person.getAge(),
            person.getHeight(),
            person.getGender() != null ? person.getGender().name() : "");
    }

    @Override
    protected Person fromLine(String line) {
        String[] parts = line.split(",");

        String name = parts[0].replace("\"", "");
        Integer age = parts[1].equals("null") ? null : Integer.parseInt(parts[1]);
        Double height = parts[2].equals("null") ? null : Double.parseDouble(parts[2]);
        String genderStr = parts[3].replace("\"", "");
        Gender gender = genderStr.isEmpty() ? null : Gender.valueOf(genderStr);

        return new Person(name, age, height, gender);
    }


}
