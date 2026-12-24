package io.github.aivanci.vulnguard.temurin;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One release from the Adoptium API. Only the release name is used, for example {@code jdk-21.0.5+11}.
 */
public record AdoptiumRelease(@JsonProperty("release_name") String releaseName) {
}
