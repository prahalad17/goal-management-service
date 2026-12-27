package com.lifetrack.gms.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AudienceValidatorTest {

    @Test
    void acceptsTokenWhenAtLeastOneAudienceMatches() {
        Jwt token = token(List.of("shared-api", "orders-api"));

        OAuth2TokenValidatorResult result = new AudienceValidator(List.of("orders-api", "billing-api")).validate(token);

        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void rejectsTokenWhenNoAudienceMatches() {
        Jwt token = token(List.of("other-api"));

        OAuth2TokenValidatorResult result = new AudienceValidator(List.of("orders-api")).validate(token);

        assertThat(result.hasErrors()).isTrue();
        assertThat(result.getErrors()).anyMatch(error -> error.getDescription().contains("audience"));
    }

    private Jwt token(List<String> audiences) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("subject")
                .issuer("https://issuer.example")
                .audience(audiences)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
