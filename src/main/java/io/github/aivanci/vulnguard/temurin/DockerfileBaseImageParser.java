package io.github.aivanci.vulnguard.temurin;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds {@code eclipse-temurin} base images in the {@code FROM} lines of a Dockerfile.
 *
 * <p>Handles multi-stage builds, {@code --platform} flags, registry prefixes and digests. Tags like
 * {@code 21.0.5_11-jre-alpine} are pinned to an exact release; tags like {@code 21-jre} float and
 * change on every pull.
 */
@Component
public class DockerfileBaseImageParser {

    private static final Pattern FROM_LINE = Pattern.compile("^\\s*FROM\\s+(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern TEMURIN_REPOSITORY = Pattern.compile("^(?:.+/)?eclipse-temurin$");
    private static final Pattern PINNED_TAG = Pattern.compile("^(\\d+)\\.(\\d+)\\.(\\d+)(?:\\.(\\d+))?_(\\d+)(?:-(.+))?$");
    private static final Pattern FEATURE_TAG = Pattern.compile("^(\\d+)(?:-(.+))?$");
    private static final String FLAG_PREFIX = "--";

    /**
     * @return every Temurin base image in the order they appear; other base images are skipped
     */
    public List<TemurinImage> parse(String dockerfile) {
        List<TemurinImage> images = new ArrayList<>();
        for (String line : dockerfile.lines().toList()) {
            imageReference(line)
                    .flatMap(DockerfileBaseImageParser::toTemurinImage)
                    .ifPresent(images::add);
        }
        return images;
    }

    /**
     * @return every base image reference in the Dockerfile, Temurin or not
     */
    public List<String> baseImages(String dockerfile) {
        return dockerfile.lines()
                .map(DockerfileBaseImageParser::imageReference)
                .flatMap(Optional::stream)
                .toList();
    }

    private static Optional<String> imageReference(String line) {
        Matcher matcher = FROM_LINE.matcher(line);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        return Arrays.stream(matcher.group(1).trim().split("\\s+"))
                .filter(token -> !token.startsWith(FLAG_PREFIX))
                .findFirst();
    }

    private static Optional<TemurinImage> toTemurinImage(String reference) {
        String withoutDigest = reference.split("@", 2)[0];
        int tagSeparator = withoutDigest.lastIndexOf(':');
        boolean hasTag = tagSeparator > withoutDigest.lastIndexOf('/');
        String repository = hasTag ? withoutDigest.substring(0, tagSeparator) : withoutDigest;
        String tag = hasTag ? withoutDigest.substring(tagSeparator + 1) : "latest";

        if (!TEMURIN_REPOSITORY.matcher(repository.toLowerCase(Locale.ROOT)).matches()) {
            return Optional.empty();
        }
        return Optional.of(fromTag(reference, tag));
    }

    private static TemurinImage fromTag(String reference, String tag) {
        Matcher pinned = PINNED_TAG.matcher(tag);
        if (pinned.matches()) {
            return new TemurinImage(reference, Integer.valueOf(pinned.group(1)), adoptiumVersion(pinned), orEmpty(pinned.group(6)));
        }
        Matcher feature = FEATURE_TAG.matcher(tag);
        if (feature.matches()) {
            return new TemurinImage(reference, Integer.valueOf(feature.group(1)), null, orEmpty(feature.group(2)));
        }
        return new TemurinImage(reference, null, null, tag);
    }

    /**
     * Tag {@code 21.0.5_11} is release {@code 21.0.5+11} in Adoptium's naming.
     */
    private static String adoptiumVersion(Matcher pinned) {
        String version = pinned.group(1) + "." + pinned.group(2) + "." + pinned.group(3)
                + (pinned.group(4) == null ? "" : "." + pinned.group(4));
        return version + "+" + pinned.group(5);
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
