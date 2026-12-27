package com.lifetrack.gms.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserProviderTest {
    private final CurrentUserProvider provider = new SecurityContextCurrentUserProvider();

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void exposesSubjectAndMappedAuthorities() {
        Jwt jwt = Jwt.withTokenValue("opaque")
                .header("alg", "none").subject("user-123")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        var auth = new JwtAuthenticationToken(jwt, List.of(() -> "SCOPE_read"));
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThat(provider.requireUserId()).isEqualTo("user-123");
        assertThat(provider.currentUser().orElseThrow().authorities()).containsExactly("SCOPE_read");
    }

    @Test void rejectsMissingAuthenticatedIdentity() {
        assertThat(provider.currentUser()).isEmpty();
        assertThatThrownBy(provider::requireUserId).isInstanceOf(IllegalStateException.class);
    }

    @Test void mapsKeycloakRealmClientRolesAndScopes() {
        Jwt jwt = Jwt.withTokenValue("opaque")
                .header("alg", "none").subject("user-123")
                .claim("scope", "read write")
                .claim("realm_access", Map.of("roles", List.of("member")))
                .claim("resource_access", Map.of("ems-api", Map.of("roles", List.of("planner"))))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();

        var authorities = new KeycloakJwtGrantedAuthoritiesConverter("ems-api").convert(jwt);
        assertThat(authorities).extracting("authority")
                .contains("SCOPE_read", "SCOPE_write", "ROLE_member", "ROLE_ems-api_planner");
    }
}
