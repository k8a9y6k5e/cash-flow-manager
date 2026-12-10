package com.krev.auth.infrastructure.security;

import com.krev.auth.application.exceptions.InvalidRefreshTokenException;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenGeneratorTest {
    @Test
    void refreshTokenIsSignedForTheUserAndHasASevenDayLifetime() throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        KeyPair keyPair = keyPairGenerator.generateKeyPair();
        JwtTokenGenerator generator = new JwtTokenGenerator(keyPair.getPrivate(), keyPair.getPublic());

        String refreshToken = generator.generateRefreshToken(1L);
        var claims = Jwts.parser()
                .verifyWith(keyPair.getPublic())
                .build()
                .parseSignedClaims(refreshToken)
                .getPayload();

        assertEquals("1", claims.getSubject());
        assertEquals("refresh", claims.get("token_type", String.class));
        assertTrue(claims.getExpiration().toInstant().isAfter(Instant.now().plusSeconds(6 * 24 * 60 * 60)));
        assertEquals(1L, generator.getUserIdFromRefreshToken(refreshToken));
    }

    @Test
    void rejectsAccessTokensAndMalformedRefreshTokens() throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        KeyPair keyPair = keyPairGenerator.generateKeyPair();
        JwtTokenGenerator generator = new JwtTokenGenerator(keyPair.getPrivate(), keyPair.getPublic());

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> generator.getUserIdFromRefreshToken(generator.generateToken(1L))
        );
        assertThrows(
                InvalidRefreshTokenException.class,
                () -> generator.getUserIdFromRefreshToken("invalid")
        );
    }
}
