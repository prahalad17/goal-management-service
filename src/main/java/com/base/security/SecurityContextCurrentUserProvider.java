package com.base.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

@Component
public class SecurityContextCurrentUserProvider implements CurrentUserProvider {
    @Override
    public Optional<CurrentUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        if (authentication instanceof JwtAuthenticationToken jwt && jwt.getToken().getSubject() != null) {
            return Optional.of(new User(jwt.getToken().getSubject(), authentication,
                    jwt.getToken().getClaims()));
        }
        return Optional.of(new User(authentication.getName(), authentication, Map.of()));
    }

    @Override
    public String requireUserId() {
        return currentUser().map(CurrentUser::userId)
                .orElseThrow(() -> new IllegalStateException("An authenticated user is required"));
    }

    private record User(String userId, Authentication authentication, Map<String, Object> attributes) implements CurrentUser {
        @Override public boolean isAuthenticated() { return authentication.isAuthenticated(); }
        @Override public Collection<String> authorities() {
            return authentication.getAuthorities().stream().map(a -> a.getAuthority()).toList();
        }
    }
}
