package io.github.aivanci.vulnguard.osv.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One package version to check, as sent to OSV's {@code /v1/querybatch}.
 */
public record OsvQuery(
        @JsonProperty("package") OsvPackage packageInfo,
        String version) {

    private static final String MAVEN_ECOSYSTEM = "Maven";

    public static OsvQuery maven(String groupId, String artifactId, String version) {
        return new OsvQuery(new OsvPackage(MAVEN_ECOSYSTEM, groupId + ":" + artifactId), version);
    }
}
