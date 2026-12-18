package io.github.aivanci.vulnguard.ping;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

/**
 * Smallest possible MCP tool. Lets a client verify the end-to-end connection
 * before any real tools exist.
 */
@Component
public class PingTool {

    @McpTool(name = "ping", description = "Checks that the vuln-guard MCP server is reachable. Returns 'pong'.")
    public String ping() {
        return "pong";
    }
}
