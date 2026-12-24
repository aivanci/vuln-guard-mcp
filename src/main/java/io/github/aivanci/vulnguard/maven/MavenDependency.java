package io.github.aivanci.vulnguard.maven;

/**
 * A dependency with a concrete version, ready to be checked for vulnerabilities.
 *
 * @param scope Maven scope as declared, {@code compile} when not declared
 */
public record MavenDependency(String groupId, String artifactId, String version, String scope) {

    public String coordinates() {
        return groupId + ":" + artifactId + ":" + version;
    }
}
