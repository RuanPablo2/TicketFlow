package com.RuanPablo2.TicketFlow.security;

import com.RuanPablo2.TicketFlow.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HexFormat;

@Service
public class TokenService {

    private static final String TYPE_CLAIM = "type";
    private static final String PASSWORD_CLAIM = "pwd";
    private static final String PASSWORD_RESET_TYPE = "PASSWORD_RESET";
    private static final long PASSWORD_RESET_EXPIRATION = 1000 * 60 * 15;

    private final SecretKey signingKey;
    private final long expiration;

    public TokenService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") long expiration) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
    }

    public String generateToken(User user) {
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(signingKey)
                .compact();
    }

    public String validateTokenAndGetSubject(String token) {
        Claims claims = parse(token);
        if (claims == null || claims.get(TYPE_CLAIM) != null) {
            return null;
        }
        return claims.getSubject();
    }

    public String generatePasswordResetToken(User user) {
        return Jwts.builder()
                .subject(user.getEmail())
                .claim(TYPE_CLAIM, PASSWORD_RESET_TYPE)
                .claim(PASSWORD_CLAIM, passwordFingerprint(user))
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + PASSWORD_RESET_EXPIRATION))
                .signWith(signingKey)
                .compact();
    }

    public String validatePasswordResetToken(String token) {
        Claims claims = parsePasswordReset(token);
        return claims == null ? null : claims.getSubject();
    }

    public boolean isPasswordResetTokenUnused(String token, User user) {
        Claims claims = parsePasswordReset(token);
        return claims != null && passwordFingerprint(user).equals(claims.get(PASSWORD_CLAIM));
    }

    private Claims parsePasswordReset(String token) {
        Claims claims = parse(token);
        if (claims == null || !PASSWORD_RESET_TYPE.equals(claims.get(TYPE_CLAIM))) {
            return null;
        }
        return claims;
    }

    private Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception exception) {
            return null;
        }
    }

    private String passwordFingerprint(User user) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(user.getPassword().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
