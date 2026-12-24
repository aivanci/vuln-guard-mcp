package io.github.aivanci.vulnguard.osv;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.github.aivanci.vulnguard.osv.model.OsvBatchQueryResponse;
import io.github.aivanci.vulnguard.osv.model.OsvQuery;
import io.github.aivanci.vulnguard.osv.model.OsvVulnerability;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

class OsvClientTest {

    private static final String EXPECTED_BATCH_REQUEST = """
            {
              "queries": [
                { "package": { "ecosystem": "Maven", "name": "org.springframework:spring-web" }, "version": "6.1.2" },
                { "package": { "ecosystem": "Maven", "name": "com.google.guava:guava" }, "version": "33.0.0-jre" }
              ]
            }
            """;

    private WireMockServer osvServer;
    private OsvClient osvClient;

    @BeforeEach
    void startServer() {
        osvServer = new WireMockServer(wireMockConfig().dynamicPort());
        osvServer.start();
        osvClient = new OsvClient(RestClient.builder(), propertiesFor(osvServer));
    }

    @AfterEach
    void stopServer() {
        osvServer.stop();
    }

    @Test
    void queryBatchSendsMavenQueriesAndMapsResultsInOrder() {
        osvServer.stubFor(post("/v1/querybatch")
                .willReturn(jsonResponse("osv/querybatch-response.json")));

        OsvBatchQueryResponse response = osvClient.queryBatch(springWebAndGuavaQueries());

        osvServer.verify(postRequestedFor(urlEqualTo("/v1/querybatch"))
                .withRequestBody(equalToJson(EXPECTED_BATCH_REQUEST)));
        assertThat(response.results()).hasSize(2);
        assertThat(response.results().get(0).vulns())
                .extracting("id")
                .containsExactly("GHSA-ccgv-vj62-xf9h");
        assertThat(response.results().get(1).vulns()).isEmpty();
    }

    @Test
    void getVulnerabilityMapsAdvisoryFields() {
        osvServer.stubFor(get("/v1/vulns/GHSA-ccgv-vj62-xf9h")
                .willReturn(jsonResponse("osv/vuln-GHSA-ccgv-vj62-xf9h.json")));

        OsvVulnerability vulnerability = osvClient.getVulnerability("GHSA-ccgv-vj62-xf9h").orElseThrow();

        assertThat(vulnerability.aliases()).containsExactly("CVE-2024-22243");
        assertThat(vulnerability.databaseSpecific().severity()).isEqualTo("HIGH");
        assertThat(vulnerability.severity().getFirst().type()).isEqualTo("CVSS_V3");
        assertThat(vulnerability.affected()).hasSize(3);
        assertThat(vulnerability.affected().getFirst().packageInfo().name())
                .isEqualTo("org.springframework:spring-web");
        assertThat(vulnerability.affected().getFirst().ranges().getFirst().events())
                .extracting("fixed")
                .contains("6.1.4");
    }

    @Test
    void getVulnerabilityReturnsEmptyForUnknownId() {
        osvServer.stubFor(get("/v1/vulns/GHSA-0000-0000-0000").willReturn(notFound()));

        Optional<OsvVulnerability> vulnerability = osvClient.getVulnerability("GHSA-0000-0000-0000");

        assertThat(vulnerability).isEmpty();
    }

    private static List<OsvQuery> springWebAndGuavaQueries() {
        return List.of(
                OsvQuery.maven("org.springframework", "spring-web", "6.1.2"),
                OsvQuery.maven("com.google.guava", "guava", "33.0.0-jre"));
    }

    private static OsvProperties propertiesFor(WireMockServer server) {
        return new OsvProperties(server.baseUrl(), Duration.ofSeconds(2), Duration.ofSeconds(2));
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder jsonResponse(String resource) {
        return aResponse()
                .withHeader("Content-Type", "application/json")
                .withBody(readResource(resource));
    }

    private static String readResource(String resource) {
        try (InputStream in = OsvClientTest.class.getClassLoader().getResourceAsStream(resource)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
