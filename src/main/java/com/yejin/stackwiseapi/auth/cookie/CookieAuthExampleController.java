package com.yejin.stackwiseapi.auth.cookie;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Arrays;

@Tag(name = "Cookie Auth Example", description = "Spring Security 없이 쿠키를 직접 다루는 예제")
@RestController
@RequestMapping("/api/auth/cookie")
public class CookieAuthExampleController {

    private static final String COOKIE_NAME = "demo_login";
    private static final Duration COOKIE_MAX_AGE = Duration.ofMinutes(30);

    @Operation(summary = "로그인 쿠키 발급")
    @PostMapping("/login")
    public CookieLoginResponse login(
        @RequestBody CookieLoginRequest request,
        @Parameter(hidden = true) HttpServletResponse response
    ) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, request.email())
            .httpOnly(true)
            .secure(false)
            .path("/")
            .sameSite("Lax")
            .maxAge(COOKIE_MAX_AGE)
            .build();

        response.addHeader("Set-Cookie", cookie.toString());

        return new CookieLoginResponse(
            request.email(),
            COOKIE_NAME,
            "demo_login 쿠키 발급됨. 예제라 이메일을 그대로 넣지만 실무에서는 서명/암호화된 값을 사용해야 함."
        );
    }

    @Operation(summary = "쿠키 기반 현재 사용자 조회")
    @GetMapping("/me")
    public CookieMeResponse me(
        @CookieValue(name = COOKIE_NAME, required = false) String email,
        @Parameter(hidden = true) HttpServletRequest request
    ) {
        boolean loggedIn = email != null && !email.isBlank();
        return new CookieMeResponse(
            loggedIn,
            loggedIn ? email : null,
            Arrays.stream(request.getCookies() == null ? new Cookie[0] : request.getCookies())
                .map(Cookie::getName)
                .toList()
        );
    }

    @Operation(summary = "로그인 쿠키 삭제")
    @DeleteMapping("/logout")
    public CookieLogoutResponse logout(@Parameter(hidden = true) HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, "")
            .httpOnly(true)
            .secure(false)
            .path("/")
            .sameSite("Lax")
            .maxAge(0)
            .build();

        response.addHeader("Set-Cookie", cookie.toString());

        return new CookieLogoutResponse("demo_login 쿠키 삭제됨.");
    }

    public record CookieLoginRequest(
        @Schema(example = "boki@example.com")
        String email
    ) {
    }

    public record CookieLoginResponse(String email, String cookieName, String message) {
    }

    public record CookieMeResponse(boolean loggedIn, String email, java.util.List<String> cookieNames) {
    }

    public record CookieLogoutResponse(String message) {
    }
}
