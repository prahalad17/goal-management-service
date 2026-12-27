package com.lifetrack.gms.security;

import java.util.Collection;
import java.util.Map;

/** Provider-neutral identity of the currently authenticated caller. */
public interface CurrentUser {
    boolean isAuthenticated();
    String userId();
    Collection<String> authorities();
    Map<String, Object> attributes();
}
