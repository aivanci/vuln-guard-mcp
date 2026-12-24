package io.github.aivanci.vulnguard.scan;

import io.github.aivanci.vulnguard.maven.UnresolvedDependency;

import java.util.List;

/**
 * Result of scanning one POM.
 *
 * @param dependenciesScanned    dependencies with a known version that were checked
 * @param vulnerableDependencies how many of them have at least one vulnerability
 * @param findings               one entry per dependency and vulnerability
 * @param unresolvedDependencies dependencies that could not be checked because their version is unknown
 */
public record ScanReport(
        int dependenciesScanned,
        int vulnerableDependencies,
        List<VulnerabilityFinding> findings,
        List<UnresolvedDependency> unresolvedDependencies) {
}
