package io.github.aivanci.vulnguard.temurin;

import io.github.aivanci.vulnguard.support.McpIntegrationTest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

class CheckTemurinImageToolIntegrationTest extends McpIntegrationTest {

    @Test
    void reportsOutdatedRuntimeImage() {
        FAKE_APIS.stubFor(get(urlPathEqualTo("/v3/assets/latest/21/hotspot"))
                .willReturn(jsonResponse("adoptium/latest-21.json")));

        CallToolResult result = callTool("check_temurin_image",
                Map.of("dockerfile", "FROM eclipse-temurin:21.0.5_11-jre-alpine\n"));

        assertThat(result.isError()).isFalse();
        JsonNode check = firstTextAsJson(result).get("temurinImages").get(0);
        assertThat(check.get("status").asString()).isEqualTo("OUTDATED");
        assertThat(check.get("recommendedImage").asString()).isEqualTo("eclipse-temurin:21.0.6_7-jre-alpine");
    }
}
