package com.krev.auth.infrastructure.controller;

import com.krev.auth.application.port.in.UserGetInformationsUseCase;
import com.krev.auth.application.port.in.dto.UserInformationsDto;
import com.krev.auth.infrastructure.controller.dto.UserInformationsResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    UserGetInformationsUseCase useCase;

    @InjectMocks
    UserController controller;

    @Test
    void resolvesIdFromAuthenticatedPrincipal() {
        when(useCase.execute(1L))
                .thenReturn(new UserInformationsDto("test", "test@example.com", 75L));

        var authentication = new UsernamePasswordAuthenticationToken(
                "1",
                null,
                List.of()
        );

        assertEquals(
                new UserInformationsResponse("test", "test@example.com", 75L),
                controller.GetUserInformations(authentication)
        );

        verify(useCase).execute(1L);
    }
}