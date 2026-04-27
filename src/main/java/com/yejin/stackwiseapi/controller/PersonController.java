package com.yejin.stackwiseapi.controller;

import com.yejin.stackwiseapi.data.Person;
import com.yejin.stackwiseapi.dto.PersonCreateRequest;
import com.yejin.stackwiseapi.dto.PersonUpdateRequest;
import com.yejin.stackwiseapi.service.PersonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Person", description = "사람 관리 API")
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/persons")
public class PersonController {

    private final PersonService personService;

    @Operation(summary = "사람 등록", description = "새로운 사람을 등록합니다.")
    @PostMapping
    public Person addPerson(@Valid @RequestBody PersonCreateRequest request) {
        return personService.save(request.toPerson());
    }

    @Operation(summary = "사람 목록 조회", description = "등록된 모든 사람 목록을 조회합니다.")
    @GetMapping
    public List<Person> persons() {
        return personService.findAll();
    }

    @Operation(summary = "사람 단건 조회", description = "인덱스로 특정 사람을 조회합니다.")
    @GetMapping("/{index}")
    public Person person(@PathVariable int index) {
        return personService.findByIndex(index);
    }

    @Operation(summary = "사람 정보 전체 수정", description = "인덱스로 특정 사람의 모든 정보를 수정합니다.")
    @PutMapping("/{index}")
    public Person updatePerson(
        @PathVariable int index,
        @Valid @RequestBody PersonUpdateRequest request
    ) {
        return personService.update(index, request.toPerson());
    }

    @Operation(summary = "사람 이름 수정", description = "인덱스로 특정 사람의 이름만 수정합니다.")
    @PatchMapping("/{index}")
    public Person updatePersonName(
        @PathVariable int index,
        @RequestParam String newName
    ) {
        return personService.updateName(index, newName);
    }

    @Operation(summary = "사람 삭제", description = "인덱스로 특정 사람을 삭제합니다.")
    @DeleteMapping("/{index}")
    public ResponseEntity<Void> deletePerson(@PathVariable int index) {
        personService.delete(index);
        return ResponseEntity.noContent().build();
    }

}
