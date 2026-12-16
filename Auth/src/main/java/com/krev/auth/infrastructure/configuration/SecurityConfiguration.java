package com.krev.auth.infrastructure.configuration;

import com.krev.auth.infrastructure.security.GoogleLoginAuthenticationHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            GoogleLoginAuthenticationHandler googleLoginAuthenticationHandler
    ) throws Exception {
        http
                .authorizeHttpRequests(
                auth -> auth.requestMatchers(
                            "/auth/register",
                            "/auth/login",
                            "/auth/refresh",
                            "/auth/google",
                            "/oauth2/**",
                            "/login/oauth2/**"
                        )
                        .permitAll()
                        .anyRequest()
                        .authenticated()
        );

        http.oauth2ResourceServer(
                oauth2 -> oauth2.jwt(
                        Customizer.withDefaults()
                )
        );

        http.oauth2Login(oauth2 -> oauth2
                .successHandler(googleLoginAuthenticationHandler)
                .failureHandler(googleLoginAuthenticationHandler)
        );

        http.csrf(csrf -> csrf.disable());

        return http.build();
    }
}
