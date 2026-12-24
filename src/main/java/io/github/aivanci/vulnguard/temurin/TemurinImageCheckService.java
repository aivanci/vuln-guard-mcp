package io.github.aivanci.vulnguard.temurin;

import org.apache.maven.artifact.versioning.ComparableVersion;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Compares the Temurin base images of a Dockerfile with the latest Adoptium releases.
 */
@Service
public class TemurinImageCheckService {

    private final DockerfileBaseImageParser parser;
    private final AdoptiumClient adoptiumClient;

    public TemurinImageCheckService(DockerfileBaseImageParser parser, AdoptiumClient adoptiumClient) {
        this.parser = parser;
        this.adoptiumClient = adoptiumClient;
    }

    public TemurinCheckReport check(String dockerfile) {
        List<TemurinImage> temurinImages = parser.parse(dockerfile);
        LatestVersionLookup latestVersions = new LatestVersionLookup(adoptiumClient);

        List<TemurinImageCheck> checks = temurinImages.stream()
                .map(image -> checkImage(image, latestVersions))
                .toList();
        return new TemurinCheckReport(checks, otherBaseImages(dockerfile, temurinImages));
    }

    private static TemurinImageCheck checkImage(TemurinImage image, LatestVersionLookup latestVersions) {
        if (image.featureVersion() == null) {
            return unknownVersion(image, null, "The tag does not name a Java version, so it cannot be checked.");
        }
        Optional<String> latest = latestVersions.forFeature(image.featureVersion());
        if (latest.isEmpty()) {
            return unknownVersion(image, null, "Adoptium has no release for Java " + image.featureVersion() + ".");
        }
        return image.pinned()
                .map(pinned -> checkPinned(image, pinned, latest.get()))
                .orElseGet(() -> floatingTag(image, latest.get()));
    }

    private static TemurinImageCheck checkPinned(TemurinImage image, String pinned, String latest) {
        if (isOlder(pinned, latest)) {
            return new TemurinImageCheck(image.reference(), TemurinImageStatus.OUTDATED, pinned, latest,
                    image.withVersion(latest),
                    "Pinned to " + pinned + " but " + latest + " is available; update to get the latest security patches.");
        }
        return new TemurinImageCheck(image.reference(), TemurinImageStatus.UP_TO_DATE, pinned, latest, null,
                "Pinned to the latest release of Java " + image.featureVersion() + ".");
    }

    private static TemurinImageCheck floatingTag(TemurinImage image, String latest) {
        return new TemurinImageCheck(image.reference(), TemurinImageStatus.FLOATING_TAG, null, latest,
                image.withVersion(latest),
                "Floating tag: each pull may give a different release (currently " + latest
                        + "). Pin it for reproducible builds.");
    }

    private static TemurinImageCheck unknownVersion(TemurinImage image, String latest, String message) {
        return new TemurinImageCheck(image.reference(), TemurinImageStatus.UNKNOWN_VERSION, null, latest, null, message);
    }

    private List<String> otherBaseImages(String dockerfile, List<TemurinImage> temurinImages) {
        List<String> temurinReferences = temurinImages.stream().map(TemurinImage::reference).toList();
        return parser.baseImages(dockerfile).stream()
                .filter(reference -> !temurinReferences.contains(reference))
                .toList();
    }

    /**
     * Compares Adoptium versions such as {@code 21.0.5+11}: first the version, then the build number.
     * Comparing the whole string as one version would rank {@code 21.0.5+11} above {@code 21.0.5.1+3}.
     */
    static boolean isOlder(String version, String other) {
        String[] versionParts = version.split("\\+", 2);
        String[] otherParts = other.split("\\+", 2);
        int byVersion = new ComparableVersion(versionParts[0]).compareTo(new ComparableVersion(otherParts[0]));
        if (byVersion != 0) {
            return byVersion < 0;
        }
        return buildNumber(versionParts) < buildNumber(otherParts);
    }

    private static int buildNumber(String[] parts) {
        return parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
    }

    /**
     * Asks Adoptium once per feature version, so a multi-stage Dockerfile with a JDK build stage and a
     * JRE runtime stage on the same version makes one call.
     */
    private static final class LatestVersionLookup {

        private final AdoptiumClient adoptiumClient;
        private final Map<Integer, Optional<String>> cache = new HashMap<>();

        private LatestVersionLookup(AdoptiumClient adoptiumClient) {
            this.adoptiumClient = adoptiumClient;
        }

        private Optional<String> forFeature(int featureVersion) {
            return cache.computeIfAbsent(featureVersion, adoptiumClient::latestVersion);
        }
    }
}
