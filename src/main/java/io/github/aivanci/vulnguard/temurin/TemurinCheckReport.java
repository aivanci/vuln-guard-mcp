package io.github.aivanci.vulnguard.temurin;

import java.util.List;

/**
 * @param temurinImages   one check per {@code eclipse-temurin} base image
 * @param otherBaseImages base images that are not Temurin and were not checked
 */
public record TemurinCheckReport(List<TemurinImageCheck> temurinImages, List<String> otherBaseImages) {
}
