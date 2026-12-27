package com.lifetrack.gms.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Maps standard scopes and Keycloak realm/client roles to Spring authorities. */
public final class KeycloakJwtGrantedAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final String clientId;
    private final JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();

    public KeycloakJwtGrantedAuthoritiesConverter(String clientId) {
        this.clientId = clientId == null ? "" : clientId.trim();
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        Collection<GrantedAuthority> scopes = scopeConverter.convert(jwt);
        if (scopes != null) authorities.addAll(scopes);

        addRoles(authorities, roleList(jwt.getClaim("realm_access")), "ROLE_");
        if (!clientId.isEmpty()) {
            Object resourceAccessClaim = jwt.getClaim("resource_access");
            if (resourceAccessClaim instanceof Map<?, ?> resources) {
                addRoles(authorities, roleList(resources.get(clientId)), "ROLE_" + clientId + "_");
            }
        }
        return authorities;
    }

    private Collection<?> roleList(Object accessClaim) {
        if (!(accessClaim instanceof Map<?, ?> access)) return java.util.List.of();
        Object roles = access.get("roles");
        return roles instanceof Collection<?> collection ? collection : java.util.List.of();
    }

    private void addRoles(Set<GrantedAuthority> authorities, Collection<?> roles, String prefix) {
        for (Object role : roles) {
            if (role instanceof String name && !name.isBlank()) {
                authorities.add(new SimpleGrantedAuthority(prefix + name));
            }
        }
    }
}
