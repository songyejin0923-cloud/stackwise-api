# Cookie Auth Example

## 목적

Spring Security 없이 쿠키를 직접 발급/조회/삭제하는 예제임.

## API

로그인 쿠키 발급:

```bash
curl -i -X POST http://localhost:8080/api/auth/cookie/login \
  -H "Content-Type: application/json" \
  -d '{"email":"boki@example.com"}'
```

응답 헤더에 `Set-Cookie`가 내려감.

```text
Set-Cookie: demo_login=boki@example.com; Path=/; Max-Age=1800; HttpOnly; SameSite=Lax
```

쿠키 기반 사용자 확인:

```bash
curl http://localhost:8080/api/auth/cookie/me \
  -H "Cookie: demo_login=boki@example.com"
```

로그아웃:

```bash
curl -X DELETE http://localhost:8080/api/auth/cookie/logout
```

## 핵심

쿠키는 브라우저가 서버에 자동으로 다시 보내는 작은 데이터임.

```text
server -> browser: Set-Cookie
browser -> server: Cookie
```

이 예제는 구조 이해용이라 이메일을 쿠키 값에 그대로 넣음. 실무에서는 이렇게 하면 안 됨.

## 실무 주의점

- 민감한 개인정보를 쿠키 값에 평문으로 넣으면 안 됨.
- 쿠키 값은 서명하거나 암호화해야 함.
- `HttpOnly`로 JavaScript 접근을 막는 것이 기본임.
- HTTPS 환경에서는 `Secure`를 켜야 함.
- CSRF가 문제가 되는 요청 구조라면 SameSite, CSRF token 전략이 필요함.
- 서버가 상태를 들고 있지 않은 쿠키 인증은 탈취/위조 방어 설계가 핵심임.
