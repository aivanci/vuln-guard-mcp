package io.github.aivanci.vulnguard.maven;

/**
 * A dependency whose version could not be determined from the POM alone.
 *
 * @param reason why the version is unknown, for example managed by a parent or BOM
 */
public record UnresolvedDependency(String groupId, String artifactId, String reason) {
}
