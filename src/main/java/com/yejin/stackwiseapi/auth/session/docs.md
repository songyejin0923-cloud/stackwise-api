# Session Auth Example

## 목적

Spring Security 없이 `HttpSession`으로 로그인 상태를 유지하는 예제임.

## 테스트 계정

```text
email: boki@example.com
password: password123
```

## API

로그인:

```bash
curl -i -X POST http://localhost:8080/api/auth/session/login \
  -H "Content-Type: application/json" \
  -d '{"email":"boki@example.com","password":"password123"}'
```

응답 헤더에 `JSESSIONID`가 내려감.

```text
Set-Cookie: JSESSIONID=...; Path=/; HttpOnly
```

현재 사용자:

```bash
curl http://localhost:8080/api/auth/session/me \
  -H "Cookie: JSESSIONID=로그인_응답에서_받은_값"
```

로그아웃:

```bash
curl -X DELETE http://localhost:8080/api/auth/session/logout \
  -H "Cookie: JSESSIONID=로그인_응답에서_받은_값"
```

## 흐름

```text
1. 사용자가 email/password로 로그인 요청
2. 서버가 세션 생성
3. 서버가 세션 저장소에 LOGIN_USER 저장
4. 서버가 JSESSIONID 쿠키 발급
5. 브라우저가 다음 요청부터 JSESSIONID를 자동 전송
6. 서버가 JSESSIONID로 세션을 찾고 로그인 사용자 확인
```

## 쿠키 로그인과 세션 로그인의 차이

쿠키만 쓰는 방식:

```text
로그인 정보 또는 토큰이 쿠키 안에 있음
서버는 쿠키 값을 검증해서 사용자 식별
```

세션 방식:

```text
쿠키에는 세션 ID만 있음
실제 로그인 정보는 서버 세션 저장소에 있음
```

## 실무 주의점

- 이 예제는 메모리 사용자와 평문 비밀번호를 사용하므로 학습용임.
- 실무에서는 비밀번호를 BCrypt 같은 단방향 해시로 저장해야 함.
- 세션 고정 공격을 줄이기 위해 로그인 성공 시 기존 세션을 폐기하고 새 세션을 발급하는 것이 좋음.
- 서버 여러 대면 세션 공유 전략이 필요함. 예: Redis session, sticky session.
- CSRF 방어, SameSite, Secure cookie 설정도 필요함.
