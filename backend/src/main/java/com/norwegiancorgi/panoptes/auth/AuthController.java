package com.norwegiancorgi.panoptes.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Authentication and token issuance")
public class AuthController {

    private final AuthProperties properties;
    private final JwtService jwtService;

    public AuthController(AuthProperties properties, JwtService jwtService) {
        this.properties = properties;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Exchange credentials for a JWT",
            description = "Returns a signed bearer token to authenticate subsequent /api requests.")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        boolean matches = properties.username().equals(request.username())
                && properties.password().equals(request.password());
        if (!matches) {
            throw new BadCredentialsException("Invalid username or password");
        }
        JwtService.IssuedToken issued = jwtService.issue(request.username());
        return new LoginResponse(issued.token(), issued.expiresAt(), request.username());
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record LoginResponse(String token, Instant expiresAt, String username) {}
}
