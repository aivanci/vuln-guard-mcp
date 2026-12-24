package io.github.aivanci.vulnguard.scan;

import io.github.aivanci.vulnguard.support.McpIntegrationTest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static org.assertj.core.api.Assertions.assertThat;

class ScanMavenDependenciesToolIntegrationTest extends McpIntegrationTest {

    private static final String POM = """
            <project>
              <dependencies>
                <dependency>
                  <groupId>org.springframework</groupId>
                  <artifactId>spring-web</artifactId>
                  <version>6.1.2</version>
                </dependency>
                <dependency>
                  <groupId>com.google.guava</groupId>
                  <artifactId>guava</artifactId>
                  <version>33.0.0-jre</version>
                </dependency>
              </dependencies>
            </project>
            """;

    @BeforeEach
    void stubOsv() {
        FAKE_APIS.stubFor(post("/v1/querybatch")
                .willReturn(jsonResponse("osv/querybatch-response.json")));
        FAKE_APIS.stubFor(get("/v1/vulns/GHSA-ccgv-vj62-xf9h")
                .willReturn(jsonResponse("osv/vuln-GHSA-ccgv-vj62-xf9h.json")));
    }

    @Test
    void returnsVulnerableDependencyWithFixedVersion() {
        CallToolResult result = scan(POM);

        assertThat(result.isError()).isFalse();
        JsonNode report = firstTextAsJson(result);
        assertThat(report.get("dependenciesScanned").asInt()).isEqualTo(2);
        assertThat(report.get("vulnerableDependencies").asInt()).isEqualTo(1);

        JsonNode finding = report.get("findings").get(0);
        assertThat(finding.get("dependency").asString()).isEqualTo("org.springframework:spring-web:6.1.2");
        assertThat(finding.get("vulnerabilityId").asString()).isEqualTo("GHSA-ccgv-vj62-xf9h");
        assertThat(finding.get("aliases").get(0).asString()).isEqualTo("CVE-2024-22243");
        assertThat(finding.get("severity").asString()).isEqualTo("HIGH");
        assertThat(finding.get("fixedVersion").asString()).isEqualTo("6.1.4");
    }

    @Test
    void returnsToolErrorForInvalidPom() {
        CallToolResult result = scan("this is not xml");

        assertThat(result.isError()).isTrue();
        assertThat(firstText(result)).contains("Not a readable pom.xml");
    }

    private CallToolResult scan(String pomXml) {
        return callTool("scan_maven_dependencies", Map.of("pomXml", pomXml));
    }
}
