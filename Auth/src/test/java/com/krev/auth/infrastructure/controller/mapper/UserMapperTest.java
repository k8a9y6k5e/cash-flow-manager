package com.krev.auth.infrastructure.controller.mapper;

import com.krev.auth.application.port.in.dto.UserInformationsDto;
import com.krev.auth.infrastructure.controller.dto.UserInformationsResponse;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class UserMapperTest {
    @Test
    void mapsUserInformationToResponse(){
        assertEquals(
                new UserInformationsResponse(
                        "test",
                        "test@example.com",
                        1L
                ),
                new UserMapper().toController(
                                new UserInformationsDto(
                                        "test",
                                        "test@example.com",
                                        1L
                                )
                        )
        );
    }
}