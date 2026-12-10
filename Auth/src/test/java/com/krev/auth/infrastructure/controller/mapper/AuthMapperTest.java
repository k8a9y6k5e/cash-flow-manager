package com.krev.auth.infrastructure.controller.mapper;

import com.krev.auth.application.port.in.dto.*;
import com.krev.auth.infrastructure.controller.dto.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthMapperTest {

    private final AuthMapper mapper = new AuthMapper();

    @Test
    void mapsRegistrationRequestAndResponse() {
        assertEquals(
                new RegisterDto("test", "test@example.com", "password123"),
                mapper.toApplication(
                        new RegisterUserRequest("test", "password123", "test@example.com")
                )
        );

        assertEquals(
                "jwt",
                mapper.toController(new TokenPairDto("jwt", "refresh")).token()
        );
    }

    @Test
    void mapsLoginRequestAndResponse() {
        assertEquals(
                new LoginDto("test@example.com", "test", "password123"),
                mapper.toApplication(
                        new LoginUserRequest("test", "password123", "test@example.com")
                )
        );

        assertEquals(
                "jwt",
                mapper.toController(new TokenPairDto("jwt", "refresh")).token()
        );
    }
}