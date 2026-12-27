package com.lifetrack.gms.config;

import com.lifetrack.gms.security.ApiAccessDeniedHandler;
import com.lifetrack.gms.security.ApiAuthenticationEntryPoint;
import com.lifetrack.gms.security.KeycloakJwtGrantedAuthoritiesConverter;
import com.lifetrack.gms.security.RequestIdFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final Environment environment;
    private final RequestIdFilter requestIdFilter;
    private final ApiAuthenticationEntryPoint authenticationEntryPoint;
    private final ApiAccessDeniedHandler accessDeniedHandler;

    @Value("${security.oauth2.issuer-uri:}")
    private String issuerUri;

    @Value("${security.oauth2.jwk-set-uri:}")
    private String jwkSetUri;

    @Value("${security.oauth2.audiences:}")
    private String audiences;

    @Value("${security.oauth2.keycloak.client-id:}")
    private String keycloakClientId;

    public SecurityConfig(Environment environment, RequestIdFilter requestIdFilter,
                          ApiAuthenticationEntryPoint authenticationEntryPoint,
                          ApiAccessDeniedHandler accessDeniedHandler) {
        this.environment = environment;
        this.requestIdFilter = requestIdFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> {})
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(requestIdFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(
                            "/swagger-ui/**",
                            "/v3/api-docs/**",
                            "/actuator/health/**",
                            "/actuator/info",
                            "/error"
                    ).permitAll();
                    if (issuerUri == null || issuerUri.isBlank()) {
                        boolean localProfile = environment.acceptsProfiles(Profiles.of("local", "test"));
                        if (!localProfile) {
                            throw new IllegalStateException("OAUTH2_ISSUER_URI is required outside local and test profiles");
                        }
                        auth.anyRequest().permitAll();
                    } else {
                        requireAudiences(audiences);
                        auth.anyRequest().authenticated();
                    }
                });

        if (issuerUri != null && !issuerUri.isBlank()) {
            http.oauth2ResourceServer(oauth2 -> oauth2
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler)
                    .jwt(jwt -> jwt.decoder(jwtDecoder())
                            .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        }

        return http.build();
    }

    @Bean
    public FilterRegistrationBean<RequestIdFilter> requestIdFilterServletRegistration(RequestIdFilter filter) {
        FilterRegistrationBean<RequestIdFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        if (issuerUri == null || issuerUri.isBlank()) {
            return token -> { throw new IllegalStateException("Configure security.oauth2.issuer-uri to enable JWT validation"); };
        }
        List<String> acceptedAudiences = requireAudiences(audiences);
        NimbusJwtDecoder decoder = jwkSetUri == null || jwkSetUri.isBlank()
                ? (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(issuerUri)
                : NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuerUri),
                new AudienceValidator(acceptedAudiences)
        );
        decoder.setJwtValidator(validator);
        return decoder;
    }

    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakJwtGrantedAuthoritiesConverter(keycloakClientId));
        return converter;
    }

    static List<String> parseAudiences(String audiences) {
        if (audiences == null || audiences.isBlank()) return List.of();
        return Arrays.stream(audiences.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }

    static List<String> requireAudiences(String audiences) {
        List<String> acceptedAudiences = parseAudiences(audiences);
        if (acceptedAudiences.isEmpty()) {
            throw new IllegalStateException("OAUTH2_AUDIENCES must contain at least one non-empty audience");
        }
        return acceptedAudiences;
    }
}
