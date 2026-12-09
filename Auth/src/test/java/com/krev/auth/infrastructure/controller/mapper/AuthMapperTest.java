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
                mapper.toController(new RegisterReturnDto("jwt", "refresh")).token()
        );
        assertEquals("refresh", mapper.toController(new RegisterReturnDto("jwt", "refresh")).refreshToken());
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
                mapper.toController(new LoginReturnDto("jwt", "refresh")).token()
        );
        assertEquals("refresh", mapper.toController(new LoginReturnDto("jwt", "refresh")).refreshToken());
    }
}