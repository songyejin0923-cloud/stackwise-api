package com.yejin.stackwiseapi.email;

import com.yejin.stackwiseapi.email.EmailTemplateService.OrderInfo;
import com.yejin.stackwiseapi.email.EmailTemplateService.OrderItem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 이메일 템플릿 미리보기 API
 * <pre>
 * 실제 이메일 발송 없이 HTML 미리보기만 제공
 *
 * 실무에서 이메일 발송:
 * 1. spring-boot-starter-mail 의존성 추가
 * 2. JavaMailSender 주입
 * 3. MimeMessage 생성 후 HTML 본문 설정
 * 4. mailSender.send(message)
 * </pre>
 */
@Tag(name = "Email Template", description = "Thymeleaf 이메일 템플릿 HTML 생성 예제")
@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
public class EmailTemplateController {

    private final EmailTemplateService emailTemplateService;

    @Operation(summary = "회원가입 환영 이메일 미리보기")
    @GetMapping(value = "/preview/welcome", produces = MediaType.TEXT_HTML_VALUE)
    public String previewWelcomeEmail(
        @RequestParam(defaultValue = "홍길동") String name,
        @RequestParam(defaultValue = "hong@example.com") String email
    ) {
        return emailTemplateService.generateWelcomeEmail(name, email);
    }

    @Operation(summary = "비밀번호 재설정 이메일 미리보기")
    @GetMapping(value = "/preview/password-reset", produces = MediaType.TEXT_HTML_VALUE)
    public String previewPasswordResetEmail(
        @RequestParam(defaultValue = "홍길동") String name
    ) {
        String resetToken = UUID.randomUUID().toString();
        return emailTemplateService.generatePasswordResetEmail(name, resetToken);
    }

    @Operation(summary = "주문 완료 이메일 미리보기")
    @GetMapping(value = "/preview/order-confirm", produces = MediaType.TEXT_HTML_VALUE)
    public String previewOrderConfirmEmail() {
        OrderInfo sampleOrder = new OrderInfo(
            "홍길동",
            "ORD-" + System.currentTimeMillis(),
            LocalDateTime.now(),
            List.of(
                new OrderItem("맥북 프로 14인치", 1, 2_500_000),
                new OrderItem("에어팟 프로", 2, 350_000),
                new OrderItem("매직 마우스", 1, 129_000)
            ),
            3_329_000,
            "서울시 강남구 테헤란로 123, 456호"
        );
        return emailTemplateService.generateOrderConfirmEmail(sampleOrder);
    }

    @Operation(summary = "회원가입 환영 이메일 생성 (JSON 응답)")
    @PostMapping("/generate/welcome")
    public EmailGenerateResponse generateWelcomeEmail(@RequestBody WelcomeEmailRequest request) {
        String html = emailTemplateService.generateWelcomeEmail(request.name(), request.email());
        return new EmailGenerateResponse(
            "welcome",
            request.email(),
            "환영합니다, " + request.name() + "님!",
            html
        );
    }

    @Operation(summary = "비밀번호 재설정 이메일 생성 (JSON 응답)")
    @PostMapping("/generate/password-reset")
    public EmailGenerateResponse generatePasswordResetEmail(@RequestBody PasswordResetEmailRequest request) {
        String html = emailTemplateService.generatePasswordResetEmail(request.name(), request.resetToken());
        return new EmailGenerateResponse(
            "password-reset",
            request.email(),
            "비밀번호 재설정 안내",
            html
        );
    }

    // ==================== Request/Response DTOs ====================

    public record WelcomeEmailRequest(
        @Schema(example = "홍길동")
        String name,

        @Schema(example = "hong@example.com")
        String email
    ) {}

    public record PasswordResetEmailRequest(
        @Schema(example = "홍길동")
        String name,

        @Schema(example = "hong@example.com")
        String email,

        @Schema(example = "abc123-reset-token")
        String resetToken
    ) {}

    public record EmailGenerateResponse(
        String templateType,
        String toEmail,
        String subject,
        String htmlContent
    ) {}
}
