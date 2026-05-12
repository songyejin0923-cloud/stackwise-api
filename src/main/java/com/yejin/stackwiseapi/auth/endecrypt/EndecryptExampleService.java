package com.yejin.stackwiseapi.auth.endecrypt;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Service
public class EndecryptExampleService {

    private static final int BCRYPT_STRENGTH = 12;

    // TODO: 실제 프로젝트에서는 환경변수나 Vault에서 주입
    private static final String ENCRYPTION_KEY = "my-super-secret-encryption-key-2026";
    private static final String ENCRYPTION_SALT = "5c0744940b5c369b";

    private String hashedPassword;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(BCRYPT_STRENGTH);

    // 주민번호용: Hex 출력
    private final TextEncryptor ssnEncryptor = Encryptors.text(ENCRYPTION_KEY, ENCRYPTION_SALT);

    // 카드번호용: byte[] 출력 → Base64 인코딩
    private final BytesEncryptor cardEncryptor = Encryptors.standard(ENCRYPTION_KEY, ENCRYPTION_SALT);

    // ==================== 이메일 (Base64 인코딩, 암호화 아님) ====================
    public EmailEncodeResponse encodeEmail(EmailEncodeRequest request) {
        String encoded = Base64.getEncoder().encodeToString(request.email().getBytes(StandardCharsets.UTF_8));
        return new EmailEncodeResponse(
            request.email(),
            encoded,
            "Base64는 인코딩일 뿐 암호화가 아님! 누구나 디코딩 가능 (길이: " + encoded.length() + "자)"
        );
    }

    public EmailDecodeResponse decodeEmail(EmailDecodeRequest request) {
        byte[] decodedBytes = Base64.getDecoder().decode(request.encodedEmail());
        String email = new String(decodedBytes, StandardCharsets.UTF_8);
        return new EmailDecodeResponse(email);
    }

    // ==================== 주민번호 (Hex 출력) ====================
    public SsnEncryptResponse encryptSsn(SsnEncryptRequest request) {
        String encrypted = ssnEncryptor.encrypt(request.ssn());
        return new SsnEncryptResponse(
            encrypted,
            "Hex",
            "AES-256 암호화 → Hex 인코딩 (길이: " + encrypted.length() + "자)"
        );
    }

    public SsnDecryptResponse decryptSsn(SsnDecryptRequest request) {
        String ssn = ssnEncryptor.decrypt(request.encryptedSsn());
        return new SsnDecryptResponse(ssn);
    }

    // ==================== 카드번호 (Base64 출력) ====================
    public CardEncryptResponse encryptCard(CardEncryptRequest request) {
        byte[] encryptedBytes = cardEncryptor.encrypt(request.cardNumber().getBytes(StandardCharsets.UTF_8));
        String encrypted = Base64.getEncoder().encodeToString(encryptedBytes);
        return new CardEncryptResponse(
            encrypted,
            "Base64",
            "AES-256 암호화 → Base64 인코딩 (길이: " + encrypted.length() + "자)"
        );
    }

    public CardDecryptResponse decryptCard(CardDecryptRequest request) {
        byte[] encryptedBytes = Base64.getDecoder().decode(request.encryptedCardNumber());
        byte[] decryptedBytes = cardEncryptor.decrypt(encryptedBytes);
        String cardNumber = new String(decryptedBytes, StandardCharsets.UTF_8);
        return new CardDecryptResponse(cardNumber);
    }

    // ==================== 비밀번호 해싱 (단방향) ====================
    public PasswordHashResponse hashPassword(PasswordHashRequest request) {
        String hashedPassword = passwordEncoder.encode(request.rawPassword());
        this.hashedPassword = hashedPassword;
        return new PasswordHashResponse(
            hashedPassword,
            BCRYPT_STRENGTH,
            "비밀번호는 복호화하지 않고 matches(raw, hash)로 검증"
        );
    }

    public PasswordMatchesResponse matchesPassword(PasswordMatchesRequest request) {
        boolean matches = passwordEncoder.matches(request.rawPassword(), this.hashedPassword);
        return new PasswordMatchesResponse(matches);
    }
}
