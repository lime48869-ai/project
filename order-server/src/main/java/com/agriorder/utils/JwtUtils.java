package com.agriorder.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具：载荷包含 userId / username / role
 */
@Slf4j
@Component
public class JwtUtils {

    public static final String CLAIM_UID = "uid";
    public static final String CLAIM_UNAME = "uname";
    public static final String CLAIM_ROLE = "role";

    @Value("${order.jwt.secret}")
    private String secret;

    @Value("${order.jwt.expire-seconds:86400}")
    private long expireSeconds;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String username, String role) {
        Date now = new Date();
        Map<String, Object> claims = new HashMap<>(4);
        claims.put(CLAIM_UID, userId);
        claims.put(CLAIM_UNAME, username);
        claims.put(CLAIM_ROLE, role);
        return Jwts.builder()
                .claims(claims)
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireSeconds * 1000))
                .signWith(key())
                .compact();
    }

    public Claims parse(String token) {
        try {
            return Jwts.parser().verifyWith(key()).build()
                    .parseSignedClaims(token).getPayload();
        } catch (Exception e) {
            log.debug("Token 解析失败: {}", e.getMessage());
            return null;
        }
    }

    public Long getUserId(Claims claims) {
        Object v = claims.get(CLAIM_UID);
        return v == null ? null : Long.valueOf(v.toString());
    }

    public String getRole(Claims claims) {
        Object v = claims.get(CLAIM_ROLE);
        return v == null ? null : v.toString();
    }

    public String getUsername(Claims claims) {
        Object v = claims.get(CLAIM_UNAME);
        return v == null ? null : v.toString();
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
