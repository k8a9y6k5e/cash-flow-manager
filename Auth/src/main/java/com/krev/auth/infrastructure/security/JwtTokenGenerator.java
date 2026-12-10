package com.krev.auth.infrastructure.security;

import com.krev.auth.application.port.out.TokenGeneratorUseCase;
import com.krev.auth.application.exceptions.InvalidRefreshTokenException;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Component;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.sql.Date;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class JwtTokenGenerator implements TokenGeneratorUseCase {
    private final PrivateKey privateKey;
    private final PublicKey publicKey;

    public JwtTokenGenerator(PrivateKey privateKey, PublicKey publicKey) {
        this.privateKey = privateKey;
        this.publicKey = publicKey;
    }

    @Override
    public String generateToken(Long userId) {
        return generateToken(userId, "access", 5, ChronoUnit.MINUTES);
    }

    @Override
    public String generateRefreshToken(Long userId) {
        return generateToken(userId, "refresh", 7, ChronoUnit.DAYS);
    }

    @Override
    public Long getUserIdFromRefreshToken(String refreshToken) {
        try {
            var claims = Jwts.parser()
                    .verifyWith(publicKey)
                    .build()
                    .parseSignedClaims(refreshToken)
                    .getPayload();

            if (!"refresh".equals(claims.get("token_type", String.class))) {
                throw new InvalidRefreshTokenException();
            }

            return Long.valueOf(claims.getSubject());
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException exception) {
            throw new InvalidRefreshTokenException(exception);
        }
    }

    private String generateToken(Long userId, String tokenType, long expiration, ChronoUnit unit) {
        Instant expirationTime = Instant.now().plus(expiration, unit);
        return Jwts.builder()
                .subject(userId.toString())
                .claim("token_type", tokenType)
                .signWith(privateKey)
                .expiration(Date.from(expirationTime))
                .compact();
    }
}
