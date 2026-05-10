package com.yejin.stackwiseapi.jpa.springdata.service;

import com.yejin.stackwiseapi.jpa.springdata.entity.User;
import com.yejin.stackwiseapi.jpa.springdata.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public User createUser(String name, String email, Integer age) {

        if (userRepository.existsByEmail(email)) {
            log.warn("이미 존재하는 이메일입니다-{}", email);
            throw new IllegalArgumentException("이미 존재하는 이메일입니다: ");
        }

        User newUser = User.builder()
            .name(name)
            .email(email)
            .age(age)
            .build();

        return userRepository.save(newUser);
    }

    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> findUserById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional
    public User updateUser(Long id, String name, Integer age) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다: " + id));
        user.updateInfo(name, age);
        return user;
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new IllegalArgumentException("사용자를 찾을 수 없습니다: " + id);
        }
        userRepository.deleteById(id);
    }

    public List<User> findAdults(Integer minAge) {
        return userRepository.findAdultsSortByName(minAge);
    }

    public Double getAverageAge() {
        return userRepository.getAverageAge();
    }
}
