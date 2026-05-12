package com.yejin.stackwiseapi.auth.endecrypt;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Endecrypt Example", description = "양방향 암복호화(주민번호, 카드번호)와 비밀번호 해싱 예제")
@RestController
@RequestMapping("/api/auth/endecrypt")
@RequiredArgsConstructor
public class EndecryptExampleController {

    private final EndecryptExampleService endecryptExampleService;

    // ==================== 이메일 (Base64 인코딩, 암호화 아님) ====================
    @Operation(summary = "이메일 Base64 인코딩", description = "단순 인코딩 (암호화 아님! 누구나 디코딩 가능)")
    @PostMapping("/email/encode")
    public EmailEncodeResponse encodeEmail(@RequestBody EmailEncodeRequest request) {
        return endecryptExampleService.encodeEmail(request);
    }

    @Operation(summary = "이메일 Base64 디코딩", description = "Base64 → 원본")
    @PostMapping("/email/decode")
    public EmailDecodeResponse decodeEmail(@RequestBody EmailDecodeRequest request) {
        return endecryptExampleService.decodeEmail(request);
    }

    // ==================== 주민번호 (Hex 출력) ====================
    @Operation(summary = "주민번호 암호화", description = "AES-256 암호화 → Hex 인코딩")
    @PostMapping("/ssn/encrypt")
    public SsnEncryptResponse encryptSsn(@RequestBody SsnEncryptRequest request) {
        return endecryptExampleService.encryptSsn(request);
    }

    @Operation(summary = "주민번호 복호화", description = "Hex 디코딩 → AES-256 복호화")
    @PostMapping("/ssn/decrypt")
    public SsnDecryptResponse decryptSsn(@RequestBody SsnDecryptRequest request) {
        return endecryptExampleService.decryptSsn(request);
    }

    // ==================== 카드번호 (Base64 출력) ====================
    @Operation(summary = "카드번호 암호화", description = "AES-256 암호화 → Base64 인코딩 (Hex보다 약 30% 짧음)")
    @PostMapping("/card/encrypt")
    public CardEncryptResponse encryptCard(@RequestBody CardEncryptRequest request) {
        return endecryptExampleService.encryptCard(request);
    }

    @Operation(summary = "카드번호 복호화", description = "Base64 디코딩 → AES-256 복호화")
    @PostMapping("/card/decrypt")
    public CardDecryptResponse decryptCard(@RequestBody CardDecryptRequest request) {
        return endecryptExampleService.decryptCard(request);
    }

    // ==================== 비밀번호 해싱 (단방향) ====================
    @Operation(summary = "비밀번호 해싱", description = "BCrypt 단방향 해싱 (복호화 불가)")
    @PostMapping("/password/hash")
    public PasswordHashResponse hashPassword(@RequestBody PasswordHashRequest request) {
        return endecryptExampleService.hashPassword(request);
    }

    @Operation(summary = "비밀번호 해시 검증", description = "원본 비밀번호와 해시값 일치 여부 확인")
    @PostMapping("/password/matches")
    public PasswordMatchesResponse matchesPassword(@RequestBody PasswordMatchesRequest request) {
        return endecryptExampleService.matchesPassword(request);
    }
}
