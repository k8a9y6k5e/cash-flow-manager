package com.krev.auth.infrastructure.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoogleOAuth2ClientConfigurationTest {
    @Test
    void registersGoogleOidcClientFromEnvironmentCredentials() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                    "google-test",
                    Map.of(
                            "GOOGLE_CLIENT_ID", "test-client-id",
                            "GOOGLE_CLIENT_SECRET", "test-client-secret"
                    )
            ));
            context.register(GoogleOAuth2ClientConfiguration.class);
            context.refresh();

            var registration = context.getBean(ClientRegistrationRepository.class)
                    .findByRegistrationId("google");

            assertEquals("test-client-id", registration.getClientId());
            assertEquals(
                    "{baseUrl}/login/oauth2/code/{registrationId}",
                    registration.getRedirectUri()
            );
            assertTrue(registration.getScopes().containsAll(Set.of("openid", "email")));
        }
    }
}
