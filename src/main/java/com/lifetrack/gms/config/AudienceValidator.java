package com.lifetrack.gms.config;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

/** Ensures a bearer token was issued for at least one audience accepted by this service. */
public final class AudienceValidator implements OAuth2TokenValidator<Jwt> {

    private final List<String> acceptedAudiences;

    public AudienceValidator(List<String> acceptedAudiences) {
        this.acceptedAudiences = List.copyOf(acceptedAudiences);
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        boolean matches = token.getAudience().stream().anyMatch(acceptedAudiences::contains);
        if (matches) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                "invalid_token", "Token audience is not accepted by this service", null));
    }
}
