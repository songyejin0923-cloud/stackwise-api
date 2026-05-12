package com.yejin.stackwiseapi.email;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Thymeleaf 템플릿으로 이메일 HTML 생성 서비스
 * <pre>
 * 실무 흐름:
 * 1. DB에서 회원정보 조회
 * 2. Thymeleaf 템플릿에 변수 바인딩
 * 3. HTML 문자열 생성
 * 4. JavaMailSender로 이메일 발송
 *
 * 이 예제에서는 4번(실제 발송)을 제외하고
 * HTML 생성까지만 구현합니다.
 * </pre>
 */
@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;

    /**
     * 회원가입 환영 이메일 HTML 생성
     */
    public String generateWelcomeEmail(String name, String email) {
        Context context = new Context(Locale.KOREA);
        context.setVariable("name", name);
        context.setVariable("email", email);
        context.setVariable("registeredAt", formatDateTime(LocalDateTime.now()));
        context.setVariable("loginUrl", "https://example.com/login");

        return templateEngine.process("email/welcome", context);
    }

    /**
     * 비밀번호 재설정 이메일 HTML 생성
     */
    public String generatePasswordResetEmail(String name, String resetToken) {
        Context context = new Context(Locale.KOREA);
        context.setVariable("name", name);
        context.setVariable("resetUrl", "https://example.com/reset-password?token=" + resetToken);
        context.setVariable("expiresIn", "24시간");
        context.setVariable("requestedAt", formatDateTime(LocalDateTime.now()));

        return templateEngine.process("email/password-reset", context);
    }

    /**
     * 주문 완료 이메일 HTML 생성
     */
    public String generateOrderConfirmEmail(OrderInfo order) {
        Context context = new Context(Locale.KOREA);
        context.setVariable("customerName", order.customerName());
        context.setVariable("orderNumber", order.orderNumber());
        context.setVariable("orderDate", formatDateTime(order.orderDate()));
        context.setVariable("items", order.items());
        context.setVariable("totalAmount", String.format("%,d", order.totalAmount()));
        context.setVariable("shippingAddress", order.shippingAddress());

        return templateEngine.process("email/order-confirm", context);
    }

    /**
     * 커스텀 템플릿으로 HTML 생성
     */
    public String generateFromTemplate(String templateName, Map<String, Object> variables) {
        Context context = new Context(Locale.KOREA);
        variables.forEach(context::setVariable);

        return templateEngine.process("email/" + templateName, context);
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy년 MM월 dd일 HH:mm"));
    }

    // ==================== DTO ====================

    public record OrderInfo(
        String customerName,
        String orderNumber,
        LocalDateTime orderDate,
        List<OrderItem> items,
        int totalAmount,
        String shippingAddress
    ) {}

    public record OrderItem(
        String productName,
        int quantity,
        int price
    ) {}
}
