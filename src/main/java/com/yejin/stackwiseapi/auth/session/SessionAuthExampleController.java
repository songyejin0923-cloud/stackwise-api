package com.yejin.stackwiseapi.auth.session;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Tag(name = "Session Auth Example", description = "Spring Security 없이 HttpSession으로 로그인 상태를 유지하는 예제")
@RestController
@RequestMapping("/api/auth/session")
public class SessionAuthExampleController {

    private static final String LOGIN_USER = "LOGIN_USER";
    private static final Map<String, DemoUser> USERS = Map.of(
        "boki@example.com", new DemoUser("boki@example.com", "password123", "boki")
    );

    @Operation(summary = "세션 로그인")
    @PostMapping("/login")
    public SessionLoginResponse login(
        @RequestBody SessionLoginRequest request,
        @Parameter(hidden = true) HttpServletRequest servletRequest
    ) {
        DemoUser user = USERS.get(request.email());
        if (user == null || !user.password().equals(request.password())) {
            throw new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않음.");
        }

        HttpSession oldSession = servletRequest.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }

        HttpSession session = servletRequest.getSession(true);
        session.setAttribute(LOGIN_USER, new SessionUser(user.email(), user.name()));
        session.setMaxInactiveInterval(30 * 60);

        return new SessionLoginResponse(
            session.getId(),
            user.email(),
            user.name(),
            "로그인 성공. 브라우저는 JSESSIONID 쿠키로 세션을 유지함."
        );
    }

    @Operation(summary = "세션 현재 사용자 조회")
    @GetMapping("/me")
    public SessionMeResponse me(@Parameter(hidden = true) HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return SessionMeResponse.anonymous();
        }

        SessionUser user = (SessionUser) session.getAttribute(LOGIN_USER);
        if (user == null) {
            return SessionMeResponse.anonymous();
        }

        return new SessionMeResponse(
            true,
            session.getId(),
            user.email(),
            user.name(),
            LocalDateTime.now()
        );
    }

    @Operation(summary = "세션 로그아웃")
    @DeleteMapping("/logout")
    public SessionLogoutResponse logout(@Parameter(hidden = true) HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return new SessionLogoutResponse("세션 무효화됨.");
    }

    public record SessionLoginRequest(
        @Schema(example = "boki@example.com")
        String email,

        @Schema(example = "password123")
        String password
    ) {
    }

    public record SessionLoginResponse(String sessionId, String email, String name, String message) {
    }

    public record SessionMeResponse(
        boolean loggedIn,
        String sessionId,
        String email,
        String name,
        LocalDateTime checkedAt
    ) {

        static SessionMeResponse anonymous() {
            return new SessionMeResponse(false, null, null, null, LocalDateTime.now());
        }
    }

    public record SessionLogoutResponse(String message) {
    }

    private record DemoUser(String email, String password, String name) {
    }

    private record SessionUser(String email, String name) {
    }
}
