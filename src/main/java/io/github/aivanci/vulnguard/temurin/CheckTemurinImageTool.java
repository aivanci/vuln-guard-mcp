package io.github.aivanci.vulnguard.temurin;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * MCP tool that checks whether the Temurin base images of a Dockerfile are on the latest release.
 */
@Component
public class CheckTemurinImageTool {

    private final TemurinImageCheckService checkService;

    public CheckTemurinImageTool(TemurinImageCheckService checkService) {
        this.checkService = checkService;
    }

    @McpTool(
            name = "check_temurin_image",
            description = """
                    Checks the eclipse-temurin base images in a Dockerfile against the latest Eclipse Temurin \
                    releases from Adoptium. For each image, reports whether it is up to date, outdated or on a \
                    floating tag, and suggests a pinned image reference with the latest release. Handles \
                    multi-stage builds; other base images are listed but not checked.""")
    public TemurinCheckReport checkTemurinImage(
            @McpToolParam(description = "Full text content of the Dockerfile", required = true) String dockerfile) {
        return checkService.check(dockerfile);
    }
}
