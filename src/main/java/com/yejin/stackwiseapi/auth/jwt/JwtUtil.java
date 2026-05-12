package com.yejin.stackwiseapi.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * JWT 생성/검증 유틸
 * <pre>
 * JWT 구조:
 * Header.Payload.Signature
 *
 * Header: 알고리즘, 타입 (Base64)
 * Payload: 클레임 데이터 (Base64)
 * Signature: Header + Payload를 SecretKey로 서명
 *
 * 주의:
 * - Payload는 암호화가 아닌 Base64 인코딩 (누구나 디코딩 가능)
 * - 민감한 정보(비밀번호 등)는 절대 넣지 말 것
 * - SecretKey는 환경변수로 관리
 * </pre>
 */
public class JwtUtil {

    // TODO: 실제 프로젝트에서는 환경변수로 주입
    private static final String SECRET = "my-super-secret-jwt-key-must-be-at-least-256-bits-long-for-hs256";
    private static final SecretKey SECRET_KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    private static final long ACCESS_TOKEN_VALIDITY_SECONDS = 30 * 60; // 30분
    private static final long REFRESH_TOKEN_VALIDITY_SECONDS = 7 * 24 * 60 * 60; // 7일

    /**
     * Access Token 생성
     */
    public static String createAccessToken(String email, String name) {
        return createToken(email, name, ACCESS_TOKEN_VALIDITY_SECONDS, "access");
    }

    /**
     * Refresh Token 생성
     */
    public static String createRefreshToken(String email) {
        return createToken(email, null, REFRESH_TOKEN_VALIDITY_SECONDS, "refresh");
    }

    private static String createToken(String email, String name, long validitySeconds, String tokenType) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(validitySeconds);

        var builder = Jwts.builder()
            .subject(email)
            .claim("type", tokenType)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry));

        if (name != null) {
            builder.claim("name", name);
        }

        return builder
            .signWith(SECRET_KEY)
            .compact();
    }

    /**
     * 토큰 검증 및 클레임 추출
     */
    public static JwtResult validateToken(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(SECRET_KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload();

            return JwtResult.success(
                claims.getSubject(),
                claims.get("name", String.class),
                claims.get("type", String.class),
                claims.getIssuedAt(),
                claims.getExpiration()
            );
        } catch (ExpiredJwtException e) {
            return JwtResult.expired(e.getClaims().getSubject());
        } catch (JwtException e) {
            return JwtResult.invalid(e.getMessage());
        }
    }

    /**
     * Authorization 헤더에서 토큰 추출
     */
    public static String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        return authorizationHeader.substring(7);
    }

    public record JwtResult(
        boolean valid,
        boolean expired,
        String email,
        String name,
        String tokenType,
        Date issuedAt,
        Date expiration,
        String errorMessage
    ) {
        static JwtResult success(String email, String name, String type, Date issuedAt, Date expiration) {
            return new JwtResult(true, false, email, name, type, issuedAt, expiration, null);
        }

        static JwtResult expired(String email) {
            return new JwtResult(false, true, email, null, null, null, null, "토큰이 만료됨");
        }

        static JwtResult invalid(String message) {
            return new JwtResult(false, false, null, null, null, null, null, message);
        }
    }
}
