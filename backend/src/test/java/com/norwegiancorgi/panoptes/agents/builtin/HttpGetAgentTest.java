package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpGetAgentTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void buildUrl_returnsInputUrl_whenAbsoluteUrlProvided() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"url\":\"https://example.com/x\"}"),
                mapper.readTree("{}"));

        assertThat(url).isEqualTo("https://example.com/x");
    }

    @Test
    void buildUrl_composesBaseUrlAndPath_withLeadingSlashOnPath() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"path\":\"/foo\"}"),
                mapper.readTree("{\"baseUrl\":\"https://example.com\"}"));

        assertThat(url).isEqualTo("https://example.com/foo");
    }

    @Test
    void buildUrl_composesBaseUrlAndPath_trimmingTrailingSlashFromBase() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"path\":\"foo\"}"),
                mapper.readTree("{\"baseUrl\":\"https://example.com/\"}"));

        assertThat(url).isEqualTo("https://example.com/foo");
    }

    @Test
    void buildUrl_returnsBaseUrl_whenPathIsAbsent() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{}"),
                mapper.readTree("{\"baseUrl\":\"https://example.com\"}"));

        assertThat(url).isEqualTo("https://example.com");
    }

    @Test
    void buildUrl_appendsDefaultQueryParams_fromParameters() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"url\":\"https://ex.com\"}"),
                mapper.readTree("{\"defaultQueryParams\":{\"api_key\":\"secret\"}}"));

        assertThat(url).contains("api_key=secret");
    }

    @Test
    void buildUrl_mergesQueryParams_inputOverridesDefaults() throws Exception {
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
    void buildUrl_urlEncodesQueryParamKeysAndValues() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"url\":\"https://ex.com\",\"queryParams\":{\"q\":\"hello world\"}}"),
                mapper.readTree("{}"));

        assertThat(url).endsWith("?q=hello+world");
    }

    @Test
    void buildUrl_throws_whenNoUrlAndNoBaseUrl() throws Exception {
        assertThatThrownBy(() -> HttpGetAgent.buildUrl(
                mapper.readTree("{}"),
                mapper.readTree("{}")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("url");
    }

    @Test
    void buildUrl_preservesExistingQueryStringInUrl() throws Exception {
        String url = HttpGetAgent.buildUrl(
                mapper.readTree("{\"url\":\"https://ex.com?existing=1\",\"queryParams\":{\"extra\":\"2\"}}"),
                mapper.readTree("{}"));

        assertThat(url).contains("existing=1").contains("extra=2");
    }
}
