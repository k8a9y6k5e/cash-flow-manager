package com.krev.auth.infrastructure.controller;

import com.krev.auth.application.port.in.RefreshTokenUseCase;
import com.krev.auth.application.port.in.UserLoginUseCase;
import com.krev.auth.application.port.in.UserRegisterUseCase;
import com.krev.auth.application.port.in.dto.*;
import com.krev.auth.application.exceptions.EmailAlreadyInUseException;
import com.krev.auth.application.exceptions.InvalidCredentialsException;
import com.krev.auth.application.exceptions.InvalidRefreshTokenException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {
    @Mock UserRegisterUseCase register;
    @Mock UserLoginUseCase login;
    @Mock RefreshTokenUseCase refresh;

    private MockMvc mvc;
    private ObjectMapper json;
    private LocalValidatorFactoryBean validator;

    @BeforeEach void setUp(){
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        json=new ObjectMapper();
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(register, login, refresh))
                .setValidator(validator)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void close(){
        validator.close();
    }

    @Test
    void registersValidRequestAndReturnsToken() throws Exception {
        RegisterDto dto = new RegisterDto(
                "test",
                "test@example.com",
                "password123"
        );

        when(register.execute(dto))
                .thenReturn(new TokenPairDto("register-token", "register-refresh"));

        mvc.perform(
            post("/auth/register")
                    .contentType(APPLICATION_JSON)
                    .content(json.writeValueAsString(dto))
            ).andExpect(status().isOk())
            .andExpect(
                    jsonPath("$.token")
                        .value("register-token")
            );

        verify(register).execute(dto);
    }

    @Test
    void rejectsInvalidRegistrationWithoutCallingUseCase() throws Exception {
        String body="{\"username\":\" \",\"password\":\"short\",\"email\":\"invalid\"}";

        mvc.perform(
                post("/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content(body)
        ).andExpect(status().isBadRequest());

        verify(register,never())
                .execute(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void logsInValidRequestAndReturnsToken() throws Exception {
        LoginDto dto = new LoginDto(
                "test@example.com",
                "test",
                "password123"
        );

        when(login.execute(dto))
                .thenReturn(new TokenPairDto("login-token", "login-refresh"));

        mvc.perform(post("/auth/login")
                .contentType(APPLICATION_JSON)
                .content("{\"username\":\"test\",\"email\":\"test@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token")
                        .value("login-token"));

        verify(login).execute(dto);
    }

    @Test
    void redirectsGoogleLoginToSpringOAuthAuthorizationEndpoint() throws Exception {
        mvc.perform(get("/auth/google"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/oauth2/authorization/google"));
    }

    @Test
    void mapsDuplicateEmailToConflictResponse() throws Exception {
        when(register.execute(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new EmailAlreadyInUseException("Email already used"));

        mvc.perform(post("/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content("{\"username\":\"test\",\"email\":\"test@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already used"));
    }

    @Test
    void mapsInvalidCredentialsToUnauthorizedResponse() throws Exception {
        when(login.execute(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new InvalidCredentialsException());

        mvc.perform(post("/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"username\":\"test\",\"password\":\"password123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void refreshesTokenPairFromRefreshToken() throws Exception {
        when(refresh.execute("valid-refresh"))
                .thenReturn(new TokenPairDto("new-access", "valid-refresh"));

        mvc.perform(post("/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content("{\"refreshToken\":\"valid-refresh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("new-access"))
                .andExpect(jsonPath("$.refreshToken").value("valid-refresh"));

        verify(refresh).execute("valid-refresh");
    }

    @Test
    void rejectsBlankRefreshTokenWithoutCallingUseCase() throws Exception {
        mvc.perform(post("/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content("{\"refreshToken\":\" \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(refresh);
    }

    @Test
    void mapsInvalidRefreshTokenToUnauthorizedResponse() throws Exception {
        when(refresh.execute("invalid")).thenThrow(new InvalidRefreshTokenException());

        mvc.perform(post("/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content("{\"refreshToken\":\"invalid\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid refresh token"));
    }
}