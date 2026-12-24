package io.github.aivanci.vulnguard.temurin;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DockerfileBaseImageParserTest {

    private final DockerfileBaseImageParser parser = new DockerfileBaseImageParser();

    @Test
    void parsesPinnedAndFloatingTagsInMultiStageBuild() {
        String dockerfile = """
                FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk-jammy AS build
                WORKDIR /app
                RUN ./mvnw package

                from eclipse-temurin:21.0.5_11-jre-alpine
                COPY --from=build /app/target/app.jar /app.jar
                """;

        List<TemurinImage> images = parser.parse(dockerfile);

        assertThat(images).containsExactly(
                new TemurinImage("eclipse-temurin:21-jdk-jammy", 21, null, "jdk-jammy"),
                new TemurinImage("eclipse-temurin:21.0.5_11-jre-alpine", 21, "21.0.5+11", "jre-alpine"));
    }

    @Test
    void handlesRegistryPrefixDigestAndFourPartVersions() {
        String dockerfile = """
                FROM docker.io/library/eclipse-temurin:21.0.5.1_3-jre@sha256:abc123
                """;

        assertThat(parser.parse(dockerfile)).containsExactly(
                new TemurinImage("docker.io/library/eclipse-temurin:21.0.5.1_3-jre@sha256:abc123", 21, "21.0.5.1+3", "jre"));
    }

    @Test
    void reportsUntaggedImageWithoutVersion() {
        assertThat(parser.parse("FROM eclipse-temurin")).containsExactly(
                new TemurinImage("eclipse-temurin", null, null, "latest"));
    }

    @Test
    void skipsOtherBaseImagesButListsThemSeparately() {
        String dockerfile = """
                FROM maven:3.9-eclipse-temurin-21 AS build
                FROM gcr.io/distroless/java21-debian12
                """;

        assertThat(parser.parse(dockerfile)).isEmpty();
        assertThat(parser.baseImages(dockerfile))
                .containsExactly("maven:3.9-eclipse-temurin-21", "gcr.io/distroless/java21-debian12");
    }

    @Test
    void keepsVariantWhenPinningToAnotherVersion() {
        TemurinImage image = new TemurinImage("eclipse-temurin:21-jre-alpine", 21, null, "jre-alpine");

        assertThat(image.withVersion("21.0.6+7")).isEqualTo("eclipse-temurin:21.0.6_7-jre-alpine");
    }
}
