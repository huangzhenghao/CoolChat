package com.coolchat.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class JwtUtil {

    private static final String SECRET = resolveSecret();
    private static final long EXPIRATION_MS = 7 * 24 * 60 * 60 * 1000L;
    private static final SecretKeySpec KEY_SPEC = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), SignatureAlgorithm.HS256.getJcaName());

    private static String resolveSecret() {
        String env = System.getenv("COOLCHAT_JWT_SECRET");
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        String prop = System.getProperty("coolchat.jwt.secret");
        if (prop != null && !prop.trim().isEmpty()) {
            return prop.trim();
        }
        return "coolchat-secret-key-2024";
    }

    public static String generate(Long userId, String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);

        Date now = new Date();
        Date exp = new Date(now.getTime() + EXPIRATION_MS);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(now)
                .setExpiration(exp)
                .signWith(SignatureAlgorithm.HS256, KEY_SPEC)
                .compact();
    }

    public static Long parseUserId(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(KEY_SPEC)
                .parseClaimsJws(token)
                .getBody();
        Object val = claims.get("userId");
        if (val instanceof Long) return (Long) val;
        if (val instanceof Number) return ((Number) val).longValue();
        return Long.parseLong(val.toString());
    }
}
