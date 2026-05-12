package com.yejin.stackwiseapi.auth.jwt;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.Map;

/**
 * JWT 인증 예제
 * <pre>
 * JWT vs 세션 비교:
 *
 * | 구분    | 세션                    | JWT                      |
 * |---------|-------------------------|--------------------------|
 * | 저장    | 서버 메모리/Redis       | 클라이언트 (토큰 자체)   |
 * | 상태    | Stateful               | Stateless                |
 * | 확장성  | 세션 공유 필요          | 서버 간 공유 불필요      |
 * | 무효화  | 즉시 가능 (세션 삭제)   | 어려움 (만료까지 유효)   |
 * | 용량    | 세션 ID만 전송          | 토큰 전체 전송 (크기↑)   |
 *
 * JWT 사용 시 주의:
 * 1. Payload는 암호화가 아닌 Base64 → 민감 정보 금지
 * 2. 토큰 탈취 시 만료 전까지 사용 가능 → 짧은 만료 시간 + Refresh Token
 * 3. 로그아웃 시 즉시 무효화 어려움 → 블랙리스트 또는 토큰 버전 관리
 * </pre>
 */
@Tag(name = "JWT Auth Example", description = "Spring Security 없이 JWT로 인증하는 예제")
@RestController
@RequestMapping("/api/auth/jwt")
public class JwtAuthExampleController {

    private static final Map<String, DemoUser> USERS = Map.of(
        "boki@example.com", new DemoUser("boki@example.com", "password123", "boki")
    );

    @Operation(summary = "JWT 로그인", description = "Access Token + Refresh Token 발급")
    @PostMapping("/login")
    public JwtLoginResponse login(@RequestBody JwtLoginRequest request) {
        DemoUser user = USERS.get(request.email());
        if (user == null || !user.password().equals(request.password())) {
            throw new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않음.");
        }

        String accessToken = JwtUtil.createAccessToken(user.email(), user.name());
        String refreshToken = JwtUtil.createRefreshToken(user.email());

        return new JwtLoginResponse(
            accessToken,
            refreshToken,
            "Bearer",
            "Access Token은 Authorization: Bearer {token} 헤더로 전송"
        );
    }

    @Operation(summary = "JWT 현재 사용자 조회", description = "Authorization: Bearer {token} 헤더 필요")
    @GetMapping("/me")
    public JwtMeResponse me(
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String token = JwtUtil.extractToken(authHeader);
        if (token == null) {
            return JwtMeResponse.noToken();
        }

        JwtUtil.JwtResult result = JwtUtil.validateToken(token);

        if (result.expired()) {
            return JwtMeResponse.expired();
        }

        if (!result.valid()) {
            return JwtMeResponse.invalid(result.errorMessage());
        }

        return new JwtMeResponse(
            true,
            result.email(),
            result.name(),
            result.tokenType(),
            result.issuedAt(),
            result.expiration(),
            null
        );
    }

    @Operation(summary = "Access Token 갱신", description = "Refresh Token으로 새 Access Token 발급")
    @PostMapping("/refresh")
    public JwtRefreshResponse refresh(@RequestBody JwtRefreshRequest request) {
        JwtUtil.JwtResult result = JwtUtil.validateToken(request.refreshToken());

        if (!result.valid()) {
            throw new IllegalArgumentException("유효하지 않은 Refresh Token: " + result.errorMessage());
        }

        if (!"refresh".equals(result.tokenType())) {
            throw new IllegalArgumentException("Refresh Token이 아님");
        }

        // 사용자 정보 조회 (실제로는 DB에서)
        DemoUser user = USERS.get(result.email());
        if (user == null) {
            throw new IllegalArgumentException("사용자를 찾을 수 없음");
        }

        String newAccessToken = JwtUtil.createAccessToken(user.email(), user.name());

        return new JwtRefreshResponse(
            newAccessToken,
            "새 Access Token 발급됨. Refresh Token은 그대로 사용."
        );
    }

    @Operation(summary = "JWT 로그아웃 (클라이언트 측)", description = "서버는 Stateless라 할 일 없음. 클라이언트가 토큰 삭제.")
    @PostMapping("/logout")
    public JwtLogoutResponse logout() {
        return new JwtLogoutResponse(
            "JWT는 Stateless라 서버에서 무효화 불가. 클라이언트가 토큰을 삭제해야 함.",
            "실무에서는 Redis 블랙리스트 또는 토큰 버전 관리로 강제 무효화 구현"
        );
    }

    // ==================== Request/Response DTOs ====================

    public record JwtLoginRequest(
        @Schema(example = "boki@example.com")
        String email,

        @Schema(example = "password123")
        String password
    ) {}

    public record JwtLoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        String message
    ) {}

    public record JwtMeResponse(
        boolean authenticated,
        String email,
        String name,
        String tokenType,
        Date issuedAt,
        Date expiration,
        String errorMessage
    ) {
        static JwtMeResponse noToken() {
            return new JwtMeResponse(false, null, null, null, null, null,
                "Authorization 헤더 없음. 형식: Authorization: Bearer {token}");
        }

        static JwtMeResponse expired() {
            return new JwtMeResponse(false, null, null, null, null, null,
                "토큰 만료됨. /refresh로 갱신 필요");
        }

        static JwtMeResponse invalid(String message) {
            return new JwtMeResponse(false, null, null, null, null, null, message);
        }
    }

    public record JwtRefreshRequest(
        @Schema(description = "Refresh Token")
        String refreshToken
    ) {}

    public record JwtRefreshResponse(String accessToken, String message) {}

    public record JwtLogoutResponse(String message, String note) {}

    private record DemoUser(String email, String password, String name) {}
}
