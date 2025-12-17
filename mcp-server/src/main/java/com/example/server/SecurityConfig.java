package com.example.server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Must match the key in auth-server
    private static final String SHARED_SECRET = "super_secret_key_which_is_very_long_for_hs256_security";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated() // Require token for everything (MCP endpoints)
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(bearerTokenResolver())
                        .jwt(jwt -> jwt.decoder(jwtDecoder())));
        return http.build();
    }

    @Bean
    public org.springframework.security.oauth2.server.resource.web.BearerTokenResolver bearerTokenResolver() {
        org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver resolver = new org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver();
        resolver.setAllowUriQueryParameter(true);
        return request -> {
            String token = resolver.resolve(request);
            System.out.println("Security Debug: Resolving token for " + request.getRequestURI());
            System.out.println(
                    "Security Debug: Found token: " + (token != null ? "YES (Length: " + token.length() + ")" : "NO"));
            if (token == null) {
                System.out.println("Security Debug: Query String: " + request.getQueryString());
                System.out.println("Security Debug: Authorization Header: " + request.getHeader("Authorization"));
            }
            return token;
        };
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        SecretKeySpec secretKey = new SecretKeySpec(SHARED_SECRET.getBytes(), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(secretKey).build();
    }
}
