package com.yejin.stackwiseapi.controller;

import com.yejin.stackwiseapi.data.Person;
import com.yejin.stackwiseapi.dto.PersonCreateRequest;
import com.yejin.stackwiseapi.dto.PersonUpdateRequest;
import com.yejin.stackwiseapi.exception.custom.PersonNotFoundException;
import com.yejin.stackwiseapi.repository.PersonRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/persons")
public class PersonController {

    private final PersonRepository personRepository;

    @PostMapping
    public Person addPerson(
        @Valid @RequestBody PersonCreateRequest request
    ) {
        System.out.println("POST /persons 호출");
        System.out.println(request);
        Person newPerson = request.toPerson();
        personRepository.save(newPerson);

        return newPerson;
    }

    @GetMapping
    public List<Person> persons() {
        System.out.println("GET /persons 호출");

        return personRepository.findAll();
    }

    @GetMapping("/{index}")
    public Person person(
        @PathVariable int index
    ) {
        if (!personRepository.isEmpty()) {
            return personRepository.findByIndex(index);
        } else {
            log.error("해당 사람은 없습니다-{}", index);
            log.warn("해당 사람은 없습니다-{}", index);
            log.info("해당 사람은 없습니다-{}", index);
            log.debug("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }
    }

    @PutMapping("/{index}")
    public Person updatePerson(
        @PathVariable int index,
        @Valid @RequestBody PersonUpdateRequest request
    ) {
        if (!personRepository.isEmpty()) {
            Person targetPerson = personRepository.findByIndex(index);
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

    @PatchMapping("/{index}")
    public Person updatePerson2(
        @PathVariable int index,
        @RequestParam String newName
    ) {
        if (!personRepository.isEmpty()) {
            Person targetPerson = personRepository.findByIndex(index);
            targetPerson.setName(newName);

            log.info("유저 이름 업데이트 완료");

            return targetPerson;
        } else {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }
    }

    @DeleteMapping("/{index}")
//    public int deletePerson(@PathVariable int index) { //클라이언트가 삭제된 index를 받기 원할때
//    public Person deletePerson(@PathVariable int index) { //삭제된 유저 정보를index를 받기 원할때
//    public void deletePerson(@PathVariable int index) { //기본 설계
    public ResponseEntity<Void> deletePerson(@PathVariable int index) { //기본 설계+http헤더 조정
        if (!personRepository.isEmpty()) {

            personRepository.deleteByIndex(index);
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

}
