package io.github.aivanci.vulnguard.temurin;

import java.util.Optional;

/**
 * An {@code eclipse-temurin} base image reference parsed from a Dockerfile.
 *
 * @param reference      the image as written, for example {@code eclipse-temurin:21.0.5_11-jre-alpine}
 * @param featureVersion Java feature version, for example 21, or null when the tag does not say
 * @param pinnedVersion  full version in Adoptium form, for example {@code 21.0.5+11}, or null for a floating tag like {@code 21-jre}
 * @param variant        what follows the version in the tag, for example {@code jre-alpine}, or empty
 */
public record TemurinImage(String reference, Integer featureVersion, String pinnedVersion, String variant) {

    public Optional<String> pinned() {
        return Optional.ofNullable(pinnedVersion);
    }

    /**
     * The same image pinned to another version, keeping the variant, for example
     * {@code eclipse-temurin:21.0.6_7-jre-alpine}.
     */
    public String withVersion(String adoptiumVersion) {
        String tagVersion = adoptiumVersion.replace('+', '_');
        return "eclipse-temurin:" + (variant.isEmpty() ? tagVersion : tagVersion + "-" + variant);
    }
}
