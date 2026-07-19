package com.norwegiancorgi.panoptes.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private static final String SYSTEM = "system";

    private CurrentUser() {}

    /**
     * Subject id of the caller. The abstract identity string per PROJECT_BRIEF.md:
     * the JWT sub for authenticated requests, or "system" for internal callers
     * with no security context (scheduled jobs, chained invocations from the
     * RabbitMQ listener). Same field will hold the Keycloak sub claim once the
     * platform migrates to OIDC.
     */
    public static String name() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return SYSTEM;
        }
        String name = auth.getName();
        if (name == null || name.isBlank() || "anonymousUser".equals(name)) {
            return SYSTEM;
        }
        return name;
    }
}
