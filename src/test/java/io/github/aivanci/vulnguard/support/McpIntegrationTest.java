package io.github.aivanci.vulnguard.support;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/**
 * Base for tests that start the real server and call it through the official MCP Java client,
 * the same way an agent would. External APIs (OSV, Adoptium) are faked with one shared WireMock server.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class McpIntegrationTest {

    protected static final WireMockServer FAKE_APIS = startWireMock();

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    protected McpSyncClient client;

    @DynamicPropertySource
    static void pointClientsAtWireMock(DynamicPropertyRegistry registry) {
        registry.add("vuln-guard.osv.base-url", FAKE_APIS::baseUrl);
        registry.add("vuln-guard.adoptium.base-url", FAKE_APIS::baseUrl);
    }

    @BeforeEach
    void connectMcpClient() {
        FAKE_APIS.resetAll();
        client = McpClient.sync(createTransport()).build();
        client.initialize();
    }

    @AfterEach
    void disconnectMcpClient() {
        client.closeGracefully();
    }

    protected CallToolResult callTool(String name, Map<String, Object> arguments) {
        return client.callTool(new CallToolRequest(name, arguments));
    }

    protected static String firstText(CallToolResult result) {
        return ((TextContent) result.content().getFirst()).text();
    }

    protected static JsonNode firstTextAsJson(CallToolResult result) {
        return JSON.readTree(firstText(result));
    }

    protected static ResponseDefinitionBuilder jsonResponse(String classpathLocation) {
        return aResponse()
                .withHeader("Content-Type", "application/json")
                .withBody(TestResources.read(classpathLocation));
    }

    private HttpClientStreamableHttpTransport createTransport() {
        return HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
                .endpoint("/mcp")
                .build();
    }

    /**
     * Started once per JVM and shared by all subclasses, so Spring can reuse one application
     * context across them. The JVM stops it on exit.
     */
    private static WireMockServer startWireMock() {
        WireMockServer server = new WireMockServer(wireMockConfig().dynamicPort());
        server.start();
        return server;
    }
}
