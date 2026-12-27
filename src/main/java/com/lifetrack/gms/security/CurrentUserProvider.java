package com.lifetrack.gms.security;

import java.util.Optional;

/** Resolves the validated security principal; business code should use this instead of parsing JWT claims. */
public interface CurrentUserProvider {
    Optional<CurrentUser> currentUser();
    String requireUserId();
}
