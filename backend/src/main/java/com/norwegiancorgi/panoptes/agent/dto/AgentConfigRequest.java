package com.norwegiancorgi.panoptes.agent.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AgentConfigRequest(
        @NotBlank
        @Size(max = 100)
        @Pattern(
                regexp = "^[a-z][a-z0-9-]*$",
                message = "must be a lowercase slug (letters, digits, hyphens; starting with a letter)"
        )
        String name,

        @Size(max = 500)
        String description,

        @NotBlank
        @Pattern(
                regexp = "^[A-Za-z0-9._-]+\\.jar$",
                message = "must be a .jar filename (no path separators)"
        )
        String jarFile,

        @NotBlank
        @Pattern(
                regexp = "^([a-zA-Z_$][a-zA-Z\\d_$]*\\.)*[a-zA-Z_$][a-zA-Z\\d_$]*$",
                message = "must be a valid Java fully-qualified class name"
        )
        String className,

        JsonNode parameters,

        @NotNull
        JsonNode inputSchema,

        @NotNull
        JsonNode outputSchema,

        List<String> subscribesTo,

        String schedule
) {}
