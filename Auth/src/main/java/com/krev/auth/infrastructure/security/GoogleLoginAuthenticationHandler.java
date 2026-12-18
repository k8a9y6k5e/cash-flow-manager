package com.krev.auth.infrastructure.security;

import com.krev.auth.application.exceptions.InvalidExternalIdentityException;
import com.krev.auth.application.port.in.GoogleLoginUseCase;
import com.krev.auth.application.port.in.dto.TokenPairDto;
import com.krev.auth.infrastructure.controller.dto.ApiErrorResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
public class GoogleLoginAuthenticationHandler implements
        AuthenticationSuccessHandler,
        AuthenticationFailureHandler {
    private final GoogleLoginUseCase googleLoginUseCase;
    private final ObjectMapper objectMapper;

    public GoogleLoginAuthenticationHandler(
            GoogleLoginUseCase googleLoginUseCase,
            ObjectMapper objectMapper
    ) {
        this.googleLoginUseCase = googleLoginUseCase;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)
                || !(oauthAuthentication.getPrincipal() instanceof OidcUser oidcUser)
                || !"google".equals(oauthAuthentication.getAuthorizedClientRegistrationId())) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Google authentication failed");
            return;
        }

        try {
            TokenPairDto tokens = googleLoginUseCase.execute(
                    oidcUser.getSubject(),
                    oidcUser.getEmail(),
                    oidcUser.getEmailVerified(),
                    oidcUser.getFullName()
            );
            response.setStatus(HttpStatus.OK.value());
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            response.setHeader(HttpHeaders.PRAGMA, "no-cache");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), tokens);
        } catch (InvalidExternalIdentityException exception) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Google account could not be verified");
        }
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        writeError(response, HttpStatus.UNAUTHORIZED, "Google authentication failed");
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader(HttpHeaders.PRAGMA, "no-cache");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(message));
    }
}
