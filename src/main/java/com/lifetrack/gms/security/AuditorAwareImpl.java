package com.lifetrack.gms.security;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AuditorAwareImpl implements AuditorAware<String> {

    private final CurrentUserProvider currentUserProvider;

    public AuditorAwareImpl(CurrentUserProvider currentUserProvider) {
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public Optional<String> getCurrentAuditor() {
        // Background and explicitly unauthenticated system writes are attributed consistently.
        return currentUserProvider.currentUser().map(CurrentUser::userId).or(() -> Optional.of("system"));
    }
}
