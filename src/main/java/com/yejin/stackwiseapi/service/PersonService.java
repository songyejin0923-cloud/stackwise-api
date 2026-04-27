package com.yejin.stackwiseapi.service;

import com.yejin.stackwiseapi.data.Person;
import com.yejin.stackwiseapi.exception.custom.PersonNotFoundException;
import com.yejin.stackwiseapi.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PersonService {

    private final PersonRepository personRepository;

    public Person save(Person person) {
        log.info("사람 등록: {}", person);
        return personRepository.save(person);
    }

    public List<Person> findAll() {
        log.debug("전체 사람 조회");
        return personRepository.findAll();
    }

    public Person findByIndex(int index) {
        if (personRepository.isEmpty()) {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }
        return personRepository.findByIndex(index);
    }

    public Person update(int index, Person updateData) {
        if (personRepository.isEmpty()) {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }

        Person targetPerson = personRepository.findByIndex(index);
        targetPerson.setName(updateData.getName());
        targetPerson.setAge(updateData.getAge());
        targetPerson.setHeight(updateData.getHeight());
        targetPerson.setGender(updateData.getGender());

        log.info("유저 정보 업데이트 완료: {}", targetPerson);
        return targetPerson;
    }

    public Person updateName(int index, String newName) {
        if (personRepository.isEmpty()) {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }

        Person targetPerson = personRepository.findByIndex(index);
        if (newName != null && !newName.isEmpty()) {
            targetPerson.setName(newName);
        }

        log.info("유저 이름 업데이트 완료: {}", targetPerson.getName());
        return targetPerson;
    }

    public void delete(int index) {
        if (personRepository.isEmpty()) {
            log.warn("해당 사람은 없습니다-{}", index);
            throw new PersonNotFoundException("해당 사람은 없습니다.");
        }

        personRepository.deleteByIndex(index);
        log.info("유저 삭제 완료: {}", index);
    }

}
