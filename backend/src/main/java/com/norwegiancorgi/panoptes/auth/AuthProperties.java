package com.norwegiancorgi.panoptes.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "panoptes.auth")
public record AuthProperties(
        String username,
        String password,
        String jwtSecret,
        long jwtExpiryHours
) {
    public AuthProperties {
        if (jwtExpiryHours <= 0) {
            jwtExpiryHours = 24;
        }
    }
}
