package com.busgo.config;

import com.busgo.auth.filter.JwtAuthFilter;
import com.busgo.auth.filter.RevokedTokenFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter       jwtAuthFilter;
    private final RevokedTokenFilter  revokedTokenFilter;
    private final JwtDecoder          jwtDecoder;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // No sessions — stateless JWT
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // CSRF: disabled — JWT-protected REST API, not cookie-based
            .csrf(csrf -> csrf.disable())

            // Security headers
            .headers(h -> h
                .frameOptions(fo -> fo.deny())
                .httpStrictTransportSecurity(hsts ->
                    hsts.includeSubDomains(true).maxAgeInSeconds(31536000))
                .contentSecurityPolicy(csp ->
                    csp.policyDirectives("default-src 'self'")))

            // CORS — explicitly whitelist Nigerian frontend domains
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                // Public endpoints
                .requestMatchers(
                    "/api/v1/auth/**",
                    "/api/v1/routes/search",
                    "/api/v1/schedules/search",
                    "/api/v1/schedules/*/seats",
                    "/api/v1/payments/webhook/**",   // HMAC-protected internally
                    "/actuator/health/**",
                    "/v3/api-docs/**",
                    "/swagger-ui/**"
                ).permitAll()
                // Operator endpoints
                .requestMatchers("/api/v1/operators/**")
                    .hasAnyRole("OPERATOR_ADMIN","OPERATOR_STAFF")
                // Admin endpoints
                .requestMatchers("/api/v1/admin/**")
                    .hasRole("SYS_ADMIN")
                .requestMatchers("/actuator/**")
                    .hasRole("SYS_ADMIN")
                // Everything else requires authentication
                .anyRequest().authenticated())

            // JWT resource server
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.decoder(jwtDecoder)))

            // Custom filters
            .addFilterBefore(revokedTokenFilter, BearerTokenAuthenticationFilter.class)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(
            "https://app.busgo.ng",
            "https://admin.busgo.ng",
            "https://www.busgo.ng"
        ));
        config.setAllowedMethods(List.of("GET","POST","PUT","DELETE","PATCH","OPTIONS"));
        config.setAllowedHeaders(List.of(
            "Authorization", "Content-Type",
            "X-Idempotency-Key", "X-Request-ID"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
