package com.yejin.stackwiseapi.controller;

import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.data.Person;
import com.yejin.stackwiseapi.dto.BookCreateRequest;
import com.yejin.stackwiseapi.dto.BookUpdateRequest;
import com.yejin.stackwiseapi.dto.PersonCreateRequest;
import com.yejin.stackwiseapi.dto.PersonUpdateRequest;
import com.yejin.stackwiseapi.exception.custom.BookNotFoundException;
import com.yejin.stackwiseapi.exception.custom.PersonNotFoundException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
public class OpenController {

    private List<Person> persons = new ArrayList<>();
    private List<Book> books = new ArrayList<>();

    @GetMapping("/")

    public String hello() {
        return "hello world";
    }

    @GetMapping("/param")
    public String param(
        @RequestParam String name,
        @RequestParam(defaultValue = "40") Integer age
    ) {
//        return "hello "+age+ "살 먹은 " + name + "님";
        return "hello %d살 드신 %s님".formatted(age, name);
    }


    @GetMapping("/health")
    public String health() {
        return "OK";
    }

    @PostMapping("/persons")
    public Person addPerson(
        @Valid @RequestBody PersonCreateRequest request
    ) {
        System.out.println("POST /persons 호출");
        System.out.println(request);
//        persons.add(new Person(request.getName(), request.getAge(), request.getHeight(), request.getGender()));
        Person newPerson = request.toPerson();
        persons.add(newPerson);
//        Person person = new Person("최종수", 21, 93.0, Gender.MALE);
//        System.out.println(person);
//        persons.add(person);
        return newPerson;
    }

    @GetMapping("/persons")
    public List<Person> persons() {
        System.out.println("GET /persons 호출");

//        Person person = persons.get(0);
//        System.out.println(person);
        System.out.println(persons);

//        Person person1 = persons.get(0);
//        Person person2 = persons.get(1);

//        System.out.println(person1.equals(person2));
//        System.out.println(person1 == person2);
        return persons;
//        return "";
    }

    @GetMapping("/persons/{index}")
    public Person person(
        @PathVariable int index
    ) {
        Person createdPerson = new Person();
        System.out.println(createdPerson);

        Person newPerson = Person.builder()
            .name("송예진")
            .age(21)
            .build();

        if (!persons.isEmpty()) {
            return persons.get(index);
        } else {
            log.error("해당 사람은 없습니다-{}", index);
            log.warn("해당 사람은 없습니다-{}", index);
            log.info("해당 사람은 없습니다-{}", index);
            log.debug("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }
    }

    @PutMapping("/persons/{index}")
    public Person updatePerson(
        @PathVariable int index,
        @Valid @RequestBody PersonUpdateRequest request
    ) {

        if (!persons.isEmpty()) {
            Person targetPerson = persons.get(index);
            targetPerson.setName(request.getName());
            targetPerson.setAge(request.getAge());
            targetPerson.setGender(request.getGender());
            targetPerson.setHeight(request.getHeight());

            log.info("유저 정보 업데이트 완료");

            return targetPerson;
        } else {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.", 999);
        }
    }

    @PatchMapping("/persons/{index}")
    public Person updatePerson2(
        @PathVariable int index,
        @RequestParam String newName
    ) {

        if (!persons.isEmpty()) {
            Person targetPerson = persons.get(index);
            targetPerson.setName(newName);

            log.info("유저 이름 업데이트 완료");

            return targetPerson;
        } else {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }
    }

    @DeleteMapping("/persons/{index}")
//    public int deletePerson(@PathVariable int index) { //클라이언트가 삭제된 index를 받기 원할때
//    public Person deletePerson(@PathVariable int index) { //삭제된 유저 정보를index를 받기 원할때
//    public void deletePerson(@PathVariable int index) { //기본 설계
    public ResponseEntity<Void> deletePerson(@PathVariable int index) { //기본 설계+http헤더 조정
        if (!persons.isEmpty()) {

            persons.remove(index);
            log.info("유저 삭제 완료: {}", index);

//            return index;

//            return ResponseEntity.ok().build();
            return ResponseEntity.noContent().build();
//            return ResponseEntity.status(204).build();
//            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        } else {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }
    }

    @PostMapping("/books")
    public Book addBook(
        @Valid @RequestBody BookCreateRequest request
    ) {
        System.out.println("POST /books 호출");
        System.out.println(request);

        Book newBook = request.toBook();
        books.add(newBook);

        return newBook;
    }

    @GetMapping("/books")
    public List<Book> books() {
        System.out.println("GET /books 호출");

        System.out.println(books);
        return books;
    }

    @GetMapping("/books/{index}")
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

    @PutMapping("/books/{index}")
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

    @PatchMapping("/books/{index}")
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

    @DeleteMapping("/books/{index}")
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

