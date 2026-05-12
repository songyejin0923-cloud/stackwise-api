# Endecrypt Example

## 목적

Spring Security starter는 추가하지 않고 `spring-security-crypto` 모듈만 사용함.

```kotlin
implementation("org.springframework.security:spring-security-crypto")
```

이 모듈에서 다음 기능만 가져와 사용함.

- `Encryptors.text(...)`: 문자열 양방향 암복호화
- `BCryptPasswordEncoder`: 비밀번호 단방향 해싱과 검증

## 이메일 양방향 암복호화

이메일은 나중에 원문이 필요할 수 있으므로 양방향 암호화 예제로 구성함.

암호화:

```bash
curl -X POST http://localhost:8080/api/auth/endecrypt/email/encrypt \
  -H "Content-Type: application/json" \
  -d '{
    "email": "boki@example.com",
    "password": "email-encryption-secret",
    "salt": "5c0744940b5c369b"
  }'
```

복호화:

```bash
curl -X POST http://localhost:8080/api/auth/endecrypt/email/decrypt \
  -H "Content-Type: application/json" \
  -d '{
    "password": "email-encryption-secret",
    "salt": "5c0744940b5c369b",
    "encryptedEmail": "암호화 결과값"
  }'
```

주의:

- `password`와 `salt`가 같아야 복호화 가능함.
- `salt`는 16진수 문자열이어야 함.
- 실무에서는 암호화 password/key를 요청 body로 받지 않고 환경 변수, KMS, Vault 같은 안전한 저장소에서 관리해야 함.
- 암호화된 이메일은 검색이 어려움. 검색이 필요하면 별도의 blind index나 hash 컬럼 설계 필요함.

## 비밀번호 해싱

비밀번호는 복호화하면 안 됨. 단방향 해시로 저장하고, 로그인 시 입력값과 저장된 해시가 맞는지만 확인함.

해싱:

```bash
curl -X POST http://localhost:8080/api/auth/endecrypt/password/hash \
  -H "Content-Type: application/json" \
  -d '{"rawPassword":"P@ssw0rd!123"}'
```

검증:

```bash
curl -X POST http://localhost:8080/api/auth/endecrypt/password/matches \
  -H "Content-Type: application/json" \
  -d '{
    "rawPassword": "P@ssw0rd!123",
    "hashedPassword": "BCrypt 해시 결과값"
  }'
```

BCrypt 해시는 매번 다른 salt를 내부적으로 생성하므로 같은 비밀번호를 encode해도 결과 문자열이 달라짐.

```text
raw password -> BCrypt hash -> 저장
raw password + stored hash -> matches(...) -> true/false
```

## 암호화와 해싱의 차이

```text
암호화
- 복호화 가능
- 이메일, 전화번호처럼 다시 원문이 필요한 데이터에 사용
- key 관리가 핵심

해싱
- 복호화 불가능
- 비밀번호처럼 원문을 알 필요가 없는 데이터에 사용
- matches 함수로 검증
```
