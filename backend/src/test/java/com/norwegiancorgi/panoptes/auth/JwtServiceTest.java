package com.norwegiancorgi.panoptes.auth;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET =
            "test-secret-that-is-at-least-32-bytes-long-for-hs256";

    private AuthProperties props(String secret, long expiryHours) {
        return new AuthProperties("admin", "secret", secret, expiryHours);
    }

    @Test
    void issue_returnsTokenThatCanBeParsedBack() {
        JwtService service = new JwtService(props(VALID_SECRET, 1));

        JwtService.IssuedToken issued = service.issue("alice");

        assertThat(service.parseSubject(issued.token())).isEqualTo("alice");
    }

    @Test
    void issue_expiresAtIsInTheFuture() {
        JwtService service = new JwtService(props(VALID_SECRET, 1));

        JwtService.IssuedToken issued = service.issue("alice");

        assertThat(issued.expiresAt()).isAfter(Instant.now());
    }

    @Test
    void issue_expiresAtReflectsConfiguredHours() {
        JwtService service = new JwtService(props(VALID_SECRET, 2));

        JwtService.IssuedToken issued = service.issue("alice");

        assertThat(issued.expiresAt()).isAfter(Instant.now().plusSeconds(3600));
    }

    @Test
    void parseSubject_throwsJwtException_forGarbageToken() {
        JwtService service = new JwtService(props(VALID_SECRET, 1));

        assertThatThrownBy(() -> service.parseSubject("not-a-valid-token"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void parseSubject_throwsJwtException_forTokenSignedWithDifferentKey() {
        JwtService service1 = new JwtService(props(VALID_SECRET, 1));
        JwtService service2 = new JwtService(props(
                "different-secret-that-is-also-at-least-32-bytes-!", 1));

        JwtService.IssuedToken issued = service1.issue("alice");

        assertThatThrownBy(() -> service2.parseSubject(issued.token()))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void constructor_throwsIllegalState_whenSecretIsTooShort() {
        assertThatThrownBy(() -> new JwtService(props("short", 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void constructor_succeedsWithExactly32ByteSecret() {
        String exactly32 = "12345678901234567890123456789012";
        assertThatCode(() -> new JwtService(props(exactly32, 1))).doesNotThrowAnyException();
    }

    @Test
    void authProperties_defaultsExpiryTo24Hours_whenZeroProvided() {
        AuthProperties props = new AuthProperties("admin", "secret", VALID_SECRET, 0);

        assertThat(props.jwtExpiryHours()).isEqualTo(24);
    }
}
