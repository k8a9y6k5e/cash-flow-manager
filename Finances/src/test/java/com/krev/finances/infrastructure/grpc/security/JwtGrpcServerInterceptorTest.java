package com.krev.finances.infrastructure.grpc.security;

import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtGrpcServerInterceptorTest {
    @Mock
    private JwtDecoder jwtDecoder;
    @Mock
    private ServerCall<String, String> call;
    @Mock
    private ServerCallHandler<String, String> next;

    @Test
    void rejectsRequestWithoutBearerToken() {
        JwtGrpcServerInterceptor interceptor = new JwtGrpcServerInterceptor(jwtDecoder);

        ServerCall.Listener<String> listener = interceptor.interceptCall(call, new Metadata(), next);

        assertNotNull(listener);

        ArgumentCaptor<Status> status = ArgumentCaptor.forClass(Status.class);

        verify(call).close(status.capture(), any(Metadata.class));
        assertEquals(Status.Code.UNAUTHENTICATED, status.getValue().getCode());
        verify(jwtDecoder, never()).decode(any());
        verify(next, never()).startCall(any(), any());
    }

    @Test
    void decodesBearerTokenAndMakesSubjectAvailableToGrpcHandler() {
        JwtGrpcServerInterceptor interceptor = new JwtGrpcServerInterceptor(jwtDecoder);
        Metadata headers = new Metadata();

        headers.put(Metadata.Key.of(
                "authorization",
                Metadata.ASCII_STRING_MARSHALLER),
                "Bearer valid-token"
        );

        Jwt jwt = Jwt.withTokenValue("valid-token").header("alg", "none").subject("1").build();

        when(jwtDecoder.decode("valid-token")).thenReturn(jwt);

        AtomicReference<String> authenticatedUser = new AtomicReference<>();
        ServerCall.Listener<String> expectedListener = new ServerCall.Listener<>() {};

        when(next.startCall(eq(call), any(Metadata.class))).thenAnswer(invocation -> {
            authenticatedUser.set(GrpcUserContext.USER_ID.get());
            return expectedListener;
        });

        ServerCall.Listener<String> listener = interceptor.interceptCall(call, headers, next);

        assertEquals("1", authenticatedUser.get());
        assertNotNull(listener);
        verify(jwtDecoder).decode("valid-token");
    }

    @Test
    void rejectsInvalidToken() {
        JwtGrpcServerInterceptor interceptor = new JwtGrpcServerInterceptor(jwtDecoder);

        Metadata headers = new Metadata();
        headers.put(
                Metadata.Key.of(
                        "authorization",
                        Metadata.ASCII_STRING_MARSHALLER
                ), "Bearer invalid-token"
        );

        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(new org.springframework.security.oauth2.jwt.JwtException("invalid"));

        interceptor.interceptCall(call, headers, next);

        ArgumentCaptor<Status> status = ArgumentCaptor.forClass(Status.class);

        verify(call).close(status.capture(), any(Metadata.class));
        assertEquals(Status.Code.UNAUTHENTICATED, status.getValue().getCode());
        verify(next, never()).startCall(any(), any());
    }
}
