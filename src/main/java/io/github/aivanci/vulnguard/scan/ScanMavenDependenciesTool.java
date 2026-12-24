package io.github.aivanci.vulnguard.scan;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * MCP tool that scans a pom.xml for dependencies with known vulnerabilities.
 */
@Component
public class ScanMavenDependenciesTool {

    private final VulnerabilityScanService scanService;

    public ScanMavenDependenciesTool(VulnerabilityScanService scanService) {
        this.scanService = scanService;
    }

    @McpTool(
            name = "scan_maven_dependencies",
            description = """
                    Checks the direct dependencies of a Maven pom.xml against the OSV.dev vulnerability \
                    database. Returns each vulnerable dependency with the OSV ID, CVE aliases, severity, \
                    summary and the first version that fixes it. Dependencies whose version comes from a \
                    parent POM or BOM are listed as unresolved because they cannot be checked from this file alone.""")
    public ScanReport scanMavenDependencies(
            @McpToolParam(description = "Full text content of the pom.xml file", required = true) String pomXml) {
        return scanService.scan(pomXml);
    }
}
