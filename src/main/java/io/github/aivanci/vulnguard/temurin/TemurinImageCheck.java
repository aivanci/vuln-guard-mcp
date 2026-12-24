package io.github.aivanci.vulnguard.temurin;

/**
 * Result of checking one Temurin base image.
 *
 * @param image            the image as written in the Dockerfile
 * @param currentVersion   release the image is pinned to, or null for floating or unknown tags
 * @param latestVersion    latest release of the same feature version, or null if unknown
 * @param recommendedImage image reference pinned to the latest release, or null if no change is suggested
 * @param message          one-sentence explanation for the agent
 */
public record TemurinImageCheck(
        String image,
        TemurinImageStatus status,
        String currentVersion,
        String latestVersion,
        String recommendedImage,
        String message) {
}
