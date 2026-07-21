package com.norwegiancorgi.panoptes.examples.httpget;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpGetAgentTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private HttpServer server;
    private String baseUrl;
    private final List<RecordedRequest> recorded = new ArrayList<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        recorded.clear();
    }

    @Test
    void buildUrl_returnsInputUrl_whenAbsolute() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"url\":\"https://example.com/x\"}"),
                mapper.readTree("{}"));
        assertThat(url).isEqualTo("https://example.com/x");
    }

    @Test
    void buildUrl_composesBaseUrlAndPath_handlingSlashes() throws Exception {
        assertThat(HttpGetAgent.buildUrl(
                mapper.readTree("{\"path\":\"/foo\"}"),
                mapper.readTree("{\"baseUrl\":\"https://example.com\"}")))
                .isEqualTo("https://example.com/foo");
        assertThat(HttpGetAgent.buildUrl(
                mapper.readTree("{\"path\":\"foo\"}"),
                mapper.readTree("{\"baseUrl\":\"https://example.com/\"}")))
                .isEqualTo("https://example.com/foo");
    }

    @Test
    void buildUrl_mergesQueryParams_inputWinsOnCollision() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"url\":\"https://ex.com\",\"queryParams\":{\"a\":\"input\",\"b\":\"only-input\"}}"),
                mapper.readTree("{\"defaultQueryParams\":{\"a\":\"default\",\"c\":\"only-default\"}}"));
        assertThat(url)
                .contains("a=input")
                .contains("b=only-input")
                .contains("c=only-default")
                .doesNotContain("a=default");
    }

    @Test
    void buildUrl_urlEncodesKeysAndValues() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"url\":\"https://ex.com\",\"queryParams\":{\"q\":\"hello world & friends\"}}"),
                mapper.readTree("{}"));
        assertThat(url).endsWith("?q=hello+world+%26+friends");
    }

    @Test
    void buildUrl_throws_whenNoUrlAndNoBase() {
        assertThatThrownBy(() -> HttpGetAgent.buildUrl(
                mapper.readTree("{}"),
                mapper.readTree("{}")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void execute_returnsParsedJsonBody_onSuccess() throws Exception {
        respondWith("/echo", 200, "application/json", "{\"greeting\":\"hi\",\"count\":3}");

        JsonNode output = new HttpGetAgent().execute(
                mapper.readTree("{\"path\":\"/echo\"}"),
                stubContext(mapper.readTree("{\"baseUrl\":\"" + baseUrl + "\"}")));

        assertThat(output.path("status").asInt()).isEqualTo(200);
        assertThat(output.path("body").path("greeting").asText()).isEqualTo("hi");
        assertThat(output.path("body").path("count").asInt()).isEqualTo(3);
    }

    @Test
    void execute_returnsRawString_forNonJsonBody() throws Exception {
        respondWith("/text", 200, "text/plain", "hello world");

        JsonNode output = new HttpGetAgent().execute(
                mapper.readTree("{\"url\":\"" + baseUrl + "/text\"}"),
                stubContext(mapper.createObjectNode()));

        assertThat(output.path("status").asInt()).isEqualTo(200);
        assertThat(output.path("body").asText()).isEqualTo("hello world");
    }

    @Test
    void execute_returnsNon2xx_withoutThrowing() throws Exception {
        respondWith("/missing", 404, "application/json", "{\"error\":\"not found\"}");

        JsonNode output = new HttpGetAgent().execute(
                mapper.readTree("{\"url\":\"" + baseUrl + "/missing\"}"),
                stubContext(mapper.createObjectNode()));

        assertThat(output.path("status").asInt()).isEqualTo(404);
        assertThat(output.path("body").path("error").asText()).isEqualTo("not found");
    }

    @Test
    void execute_sendsMergedHeaders_inputOverridesDefault() throws Exception {
        respondWith("/", 200, "text/plain", "ok");

        new HttpGetAgent().execute(
                mapper.readTree("{\"url\":\"" + baseUrl + "/\",\"headers\":{\"X-Trace\":\"from-input\",\"X-Only-Input\":\"yes\"}}"),
                stubContext(mapper.readTree("{\"defaultHeaders\":{\"X-Trace\":\"from-default\",\"X-Only-Default\":\"yes\"}}")));

        assertThat(recorded).hasSize(1);
        RecordedRequest req = recorded.get(0);
        assertThat(req.headers.getFirst("X-Trace")).isEqualTo("from-input");
        assertThat(req.headers.getFirst("X-Only-Default")).isEqualTo("yes");
        assertThat(req.headers.getFirst("X-Only-Input")).isEqualTo("yes");
    }

    @Test
    void execute_sendsMergedQueryParams() throws Exception {
        respondWith("/echo", 200, "text/plain", "ok");

        new HttpGetAgent().execute(
                mapper.readTree("{\"path\":\"/echo\",\"queryParams\":{\"b\":\"2\"}}"),
                stubContext(mapper.readTree("{\"baseUrl\":\"" + baseUrl + "\",\"defaultQueryParams\":{\"a\":\"1\"}}")));

        assertThat(recorded).hasSize(1);
        assertThat(recorded.get(0).query).contains("a=1").contains("b=2");
    }

    private void respondWith(String path, int status, String contentType, String body) {
        HttpHandler handler = (HttpExchange ex) -> {
            recorded.add(new RecordedRequest(ex.getRequestURI().getRawQuery(),
                    new com.sun.net.httpserver.Headers()));
            recorded.get(recorded.size() - 1).headers.putAll(ex.getRequestHeaders());
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", contentType);
            ex.sendResponseHeaders(status, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        };
        server.createContext(path, handler);
    }

    private static AgentContext stubContext(JsonNode parameters) {
        return new AgentContext() {
            @Override
            public String getAgentName() {
                return "http-get";
            }

            @Override
            public JsonNode getParameters() {
                return parameters;
            }

            @Override
            public Logger getLogger() {
                return LoggerFactory.getLogger("agent.http-get");
            }
        };
    }

    private record RecordedRequest(String query, com.sun.net.httpserver.Headers headers) {}
}
