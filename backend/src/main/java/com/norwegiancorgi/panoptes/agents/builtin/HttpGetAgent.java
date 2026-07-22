package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.norwegiancorgi.panoptes.agents.AgentTypeDefinition;
import com.norwegiancorgi.panoptes.agents.AgentTypeProvider;
import com.norwegiancorgi.panoptes.agents.AgentTypeRegistry;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HttpGetAgent implements Agent {

    private static final long DEFAULT_TIMEOUT_MS = 10_000L;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public JsonNode execute(JsonNode input, AgentContext context) throws Exception {
        JsonNode params = context.getParameters();

        URI uri = URI.create(buildUrl(input, params));
        long timeoutMs = params.path("timeoutMs").asLong(DEFAULT_TIMEOUT_MS);
        boolean followRedirects = params.path("followRedirects").asBoolean(true);

        HttpClient client = HttpClient.newBuilder()
                .followRedirects(followRedirects
                        ? HttpClient.Redirect.NORMAL
                        : HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofMillis(Math.min(timeoutMs, 5_000)))
                .build();

        HttpRequest.Builder req = HttpRequest.newBuilder()
                .uri(uri)
                .GET()
                .timeout(Duration.ofMillis(timeoutMs));

        mergedHeaders(params.path("defaultHeaders"), input.path("headers"))
                .forEach(req::header);

        context.getLogger().info("GET {}", uri);
        HttpResponse<String> response = client.send(req.build(),
                HttpResponse.BodyHandlers.ofString());

        return toOutput(response);
    }

    static String buildUrl(JsonNode input, JsonNode params) {
        String base = resolveBase(input, params);
        Map<String, String> query = mergedQueryParams(
                params.path("defaultQueryParams"), input.path("queryParams"));
        if (query.isEmpty()) {
            return base;
        }
        StringBuilder sb = new StringBuilder(base);
        boolean first = !base.contains("?");
        for (Map.Entry<String, String> entry : query.entrySet()) {
            sb.append(first ? '?' : '&');
            first = false;
            sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
            sb.append('=');
            sb.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static String resolveBase(JsonNode input, JsonNode params) {
        String inputUrl = input.path("url").asText("");
        if (!inputUrl.isBlank()) {
            return inputUrl;
        }
        String baseUrl = params.path("baseUrl").asText("");
        String path = input.path("path").asText("");
        if (baseUrl.isBlank() && path.isBlank()) {
            throw new IllegalArgumentException(
                    "input must provide 'url', or parameters must provide 'baseUrl' and input must provide 'path'");
        }
        if (baseUrl.isBlank()) {
            return path;
        }
        if (path.isBlank()) {
            return baseUrl;
        }
        String strippedBase = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        String prefixedPath = path.startsWith("/") ? path : "/" + path;
        return strippedBase + prefixedPath;
    }

    private static Map<String, String> mergedQueryParams(JsonNode defaults, JsonNode overrides) {
        return mergeStringMaps(defaults, overrides);
    }

    private static Map<String, String> mergedHeaders(JsonNode defaults, JsonNode overrides) {
        return mergeStringMaps(defaults, overrides);
    }

    private static Map<String, String> mergeStringMaps(JsonNode... layers) {
        Map<String, String> merged = new LinkedHashMap<>();
        for (JsonNode layer : layers) {
            if (layer == null || !layer.isObject()) continue;
            layer.fields().forEachRemaining(entry ->
                    merged.put(entry.getKey(), entry.getValue().asText()));
        }
        return merged;
    }

    private static JsonNode toOutput(HttpResponse<String> response) {
        ObjectNode out = JsonNodeFactory.instance.objectNode();
        out.put("status", response.statusCode());

        ObjectNode headers = out.putObject("headers");
        for (Map.Entry<String, List<String>> entry : response.headers().map().entrySet()) {
            List<String> values = entry.getValue();
            if (values.size() == 1) {
                headers.put(entry.getKey(), values.get(0));
            } else {
                ArrayNode arr = headers.putArray(entry.getKey());
                values.forEach(arr::add);
            }
        }

        String body = response.body();
        try {
            out.set("body", MAPPER.readTree(body));
        } catch (JsonProcessingException e) {
            out.put("body", body);
        }
        return out;
    }

    @Component
    public static class TypeProvider implements AgentTypeProvider {
        @Override
        public AgentTypeDefinition definition() {
            return new AgentTypeDefinition(
                    "http-get", "HTTP GET", "Makes an HTTP GET request and returns the response",
                    HttpGetAgent.class,
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "properties": {
                                "url": { "type": "string", "description": "Full URL to GET" },
                                "path": { "type": "string", "description": "Path appended to baseUrl from parameters" },
                                "queryParams": {
                                  "type": "object",
                                  "additionalProperties": { "type": "string" }
                                },
                                "headers": {
                                  "type": "object",
                                  "additionalProperties": { "type": "string" }
                                }
                              }
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "properties": {
                                "status": { "type": "integer" },
                                "headers": { "type": "object" },
                                "body": {}
                              },
                              "required": ["status", "headers", "body"]
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "baseUrl": "",
                              "defaultQueryParams": {},
                              "defaultHeaders": {},
                              "timeoutMs": 10000,
                              "followRedirects": true
                            }""")
            );
        }
    }
}
