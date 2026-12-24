package io.github.aivanci.vulnguard.temurin;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.github.aivanci.vulnguard.support.TestResources;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

class AdoptiumClientTest {

    private WireMockServer adoptiumServer;
    private AdoptiumClient adoptiumClient;

    @BeforeEach
    void startServer() {
        adoptiumServer = new WireMockServer(wireMockConfig().dynamicPort());
        adoptiumServer.start();
        AdoptiumProperties properties = new AdoptiumProperties(
                adoptiumServer.baseUrl(), Duration.ofSeconds(2), Duration.ofSeconds(2));
        adoptiumClient = new AdoptiumClient(RestClient.builder(), properties);
    }

    @AfterEach
    void stopServer() {
        adoptiumServer.stop();
    }

    @Test
    void returnsLatestVersionWithoutJdkPrefix() {
        adoptiumServer.stubFor(get(urlPathEqualTo("/v3/assets/latest/21/hotspot"))
                .withQueryParam("image_type", equalTo("jdk"))
                .withQueryParam("os", equalTo("linux"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(TestResources.read("adoptium/latest-21.json"))));

        assertThat(adoptiumClient.latestVersion(21)).contains("21.0.6+7");
    }

    @Test
    void returnsEmptyWhenNoReleaseExists() {
        adoptiumServer.stubFor(get(urlPathEqualTo("/v3/assets/latest/99/hotspot")).willReturn(okJson("[]")));

        assertThat(adoptiumClient.latestVersion(99)).isEmpty();
    }
}
