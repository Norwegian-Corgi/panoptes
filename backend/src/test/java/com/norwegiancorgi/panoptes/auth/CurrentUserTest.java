package com.norwegiancorgi.panoptes.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CurrentUserTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void name_returnsAuthenticatedUserName() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "alice", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));

        assertThat(CurrentUser.name()).isEqualTo("alice");
    }

    @Test
    void name_returnsSystem_whenNoAuthentication() {
        SecurityContextHolder.clearContext();

        assertThat(CurrentUser.name()).isEqualTo("system");
    }

    @Test
    void name_returnsSystem_whenNotAuthenticated() {
        // two-arg constructor creates an unauthenticated token
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", null));

        assertThat(CurrentUser.name()).isEqualTo("system");
    }

    @Test
    void name_returnsSystem_forAnonymousUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken(
                        "key", "anonymousUser",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThat(CurrentUser.name()).isEqualTo("system");
    }

    @Test
    void name_returnsSystem_whenPrincipalNameIsBlank() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "  ", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));

        assertThat(CurrentUser.name()).isEqualTo("system");
    }
}
