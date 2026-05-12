# Thymeleaf 이메일 템플릿

## 개요

서버에서 이메일 발송 시 HTML 본문을 Thymeleaf 템플릿으로 생성하는 예제입니다.

```
실무 흐름:
1. DB에서 회원정보 조회
2. Thymeleaf 템플릿에 변수 바인딩
3. HTML 문자열 생성
4. JavaMailSender로 이메일 발송
```

이 예제에서는 **3번(HTML 생성)까지만** 구현합니다.

---

## 의존성

```kotlin
// build.gradle.kts
implementation("org.springframework.boot:spring-boot-starter-thymeleaf")
```

---

## 파일 구조

```
email/
├── EmailTemplateService.java    // HTML 생성 서비스
├── EmailTemplateController.java // 미리보기 API
└── docs.md

resources/templates/email/
├── welcome.html          // 회원가입 환영
├── password-reset.html   // 비밀번호 재설정
└── order-confirm.html    // 주문 완료 (반복문 예제)
```

---

## API 엔드포인트

| 메서드 | URL | 설명 |
|--------|-----|------|
| GET | `/api/email/preview/welcome` | 환영 이메일 HTML 미리보기 |
| GET | `/api/email/preview/password-reset` | 비밀번호 재설정 미리보기 |
| GET | `/api/email/preview/order-confirm` | 주문 완료 미리보기 |
| POST | `/api/email/generate/welcome` | JSON 응답으로 HTML 반환 |
| POST | `/api/email/generate/password-reset` | JSON 응답으로 HTML 반환 |

---

## Thymeleaf 문법

### 변수 출력

```html
<span th:text="${name}">기본값</span>
<a th:href="${loginUrl}">로그인</a>
```

### 조건문

```html
<div th:if="${isVip}">VIP 고객</div>
<div th:unless="${isVip}">일반 고객</div>

<!-- switch -->
<div th:switch="${grade}">
    <p th:case="'GOLD'">골드 회원</p>
    <p th:case="'SILVER'">실버 회원</p>
    <p th:case="*">일반 회원</p>
</div>
```

### 반복문

```html
<tr th:each="item : ${items}">
    <td th:text="${item.productName}">상품명</td>
    <td th:text="${item.quantity}">수량</td>
    <td th:text="${item.price}">가격</td>
</tr>

<!-- 인덱스 사용 -->
<tr th:each="item, stat : ${items}">
    <td th:text="${stat.index}">0</td>  <!-- 0부터 -->
    <td th:text="${stat.count}">1</td>  <!-- 1부터 -->
</tr>
```

### 숫자/날짜 포맷

```html
<!-- 숫자: 1000 → 1,000 -->
<span th:text="${#numbers.formatInteger(price, 0, 'COMMA')}">1,000</span>

<!-- 날짜 -->
<span th:text="${#temporals.format(date, 'yyyy-MM-dd HH:mm')}">2024-01-01</span>
```

### 문자열 결합

```html
<span th:text="${name} + '님 환영합니다'">홍길동님 환영합니다</span>
<span th:text="|${name}님 환영합니다|">홍길동님 환영합니다</span>
```

---

## 코드 예시

### Service

```java
@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;

    public String generateWelcomeEmail(String name, String email) {
        Context context = new Context(Locale.KOREA);
        context.setVariable("name", name);
        context.setVariable("email", email);

        return templateEngine.process("email/welcome", context);
    }
}
```

### Template (welcome.html)

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<body>
    <h1>환영합니다!</h1>
    <p>안녕하세요, <strong th:text="${name}">홍길동</strong>님!</p>
    <p>이메일: <span th:text="${email}">hong@example.com</span></p>
</body>
</html>
```

---

## 실제 이메일 발송 (참고)

```kotlin
// build.gradle.kts
implementation("org.springframework.boot:spring-boot-starter-mail")
```

```yaml
# application.yml
spring:
  mail:
    host: smtp.gmail.com
    port: 587
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true
```

```java
@Service
@RequiredArgsConstructor
public class EmailSendService {

    private final JavaMailSender mailSender;
    private final EmailTemplateService templateService;

    public void sendWelcomeEmail(String to, String name) {
        String html = templateService.generateWelcomeEmail(name, to);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(to);
        helper.setSubject("회원가입을 환영합니다!");
        helper.setText(html, true);  // true = HTML

        mailSender.send(message);
    }
}
```

---

## 주의사항

1. **이메일 HTML은 웹과 다름**: 일부 CSS 미지원 (flex, grid 등)
2. **인라인 스타일 권장**: `<style>` 태그보다 `style=""` 속성
3. **이미지는 절대 URL**: 상대 경로 불가
4. **테스트 필수**: Gmail, Outlook 등 클라이언트별 렌더링 확인
