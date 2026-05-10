package com.yejin.stackwiseapi.jpa.springdata.controller;

import com.yejin.stackwiseapi.jpa.springdata.dto.CreateUserRequest;
import com.yejin.stackwiseapi.jpa.springdata.dto.UpdateUserRequest;
import com.yejin.stackwiseapi.jpa.springdata.entity.User;
import com.yejin.stackwiseapi.jpa.springdata.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "User")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "사용자 추가")
    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody CreateUserRequest request) {
        User user = userService.createUser(
            request.name(),
            request.email(),
            request.age()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @Operation(summary = "전체 사용자 조회")
    @GetMapping
    public List<User> getAllUsers() {
        return userService.findAllUsers();
    }

    @Operation(summary = "사용자 조회")
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        return userService.findUserById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "사용자 수정")
    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(
        @PathVariable Long id,
        @RequestBody UpdateUserRequest request
    ) {
        User updated = userService.updateUser(id, request.name(), request.age());
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "사용자 삭제")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
        @PathVariable Long id
    ) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "성인 사용자 조회")
    @GetMapping("/adults")
    public List<User> getAdults(
        @Parameter(description = "최소 나이")
        @RequestParam(defaultValue = "20") Integer minAge
    ) {
        return userService.findAdults(minAge);
    }

    @Operation(summary = "평균 나이")
    @GetMapping("/stats/average-age")
    public Double getAverage() {
        return userService.getAverageAge();
    }

}
