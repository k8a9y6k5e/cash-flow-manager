package com.krev.auth.application.service;

import com.krev.auth.application.port.in.dto.UserInformationsDto;
import com.krev.auth.application.port.out.UserRepositoryAdapter;
import com.krev.auth.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserGetInformationsServiceTest {

    @Mock
    UserRepositoryAdapter repository;

    @InjectMocks
    UserGetInformationsService service;

    @Test
    void returnsRequestedUsersPublicInformation() {
        when(repository.findById(1L))
                .thenReturn(new User(1L, "test", "secret", "test@example.com", 125L));

        assertEquals(
                new UserInformationsDto("test", "test@example.com", 125L),
                service.execute(1L)
        );

        verify(repository).findById(1L);
    }
}