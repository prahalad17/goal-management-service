package com.lifetrack.gms.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AuditorAwareImplTest {

    private final AuditorAwareImpl auditorAware = new AuditorAwareImpl(new SecurityContextCurrentUserProvider());

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsJwtSubjectAsAuditActor() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("opaque-user-id")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jwt, AuthorityUtils.createAuthorityList("SCOPE_test")));

        assertThat(auditorAware.getCurrentAuditor()).contains("opaque-user-id");
    }

    @Test
    void attributesUnauthenticatedWriteToSystem() {
        assertThat(auditorAware.getCurrentAuditor()).contains("system");
    }

    @Test
    void attributesAnonymousWriteToSystem() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThat(auditorAware.getCurrentAuditor()).contains("system");
    }
}
