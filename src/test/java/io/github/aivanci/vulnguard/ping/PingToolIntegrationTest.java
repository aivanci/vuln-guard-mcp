package io.github.aivanci.vulnguard.ping;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the real server on a random port and talks to it with the official
 * MCP Java client, the same way an agent would.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PingToolIntegrationTest {

    @LocalServerPort
    private int port;

    private McpSyncClient client;

    @BeforeEach
    void connect() {
        client = McpClient.sync(createTransport()).build();
        client.initialize();
    }

    @AfterEach
    void disconnect() {
        client.closeGracefully();
    }

    @Test
    void listsPingTool() {
        var toolNames = client.listTools().tools().stream()
                .map(Tool::name)
                .toList();

        assertThat(toolNames).contains("ping");
    }

    @Test
    void pingReturnsPong() {
        CallToolResult result = client.callTool(pingRequest());

        assertThat(result.isError()).isFalse();
        assertThat(firstText(result)).isEqualTo("pong");
    }

    private HttpClientStreamableHttpTransport createTransport() {
        return HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
                .endpoint("/mcp")
                .build();
    }

    private static CallToolRequest pingRequest() {
        return new CallToolRequest("ping", Map.of());
    }

    private static String firstText(CallToolResult result) {
        return ((TextContent) result.content().getFirst()).text();
    }
}
