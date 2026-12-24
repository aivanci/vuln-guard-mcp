package io.github.aivanci.vulnguard.temurin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TemurinImageCheckServiceTest {

    private AdoptiumClient adoptiumClient;
    private TemurinImageCheckService checkService;

    @BeforeEach
    void setUp() {
        adoptiumClient = mock(AdoptiumClient.class);
        checkService = new TemurinImageCheckService(new DockerfileBaseImageParser(), adoptiumClient);
    }

    @Test
    void reportsOutdatedPinnedImageWithRecommendation() {
        when(adoptiumClient.latestVersion(21)).thenReturn(Optional.of("21.0.6+7"));

        TemurinImageCheck check = singleCheck("FROM eclipse-temurin:21.0.5_11-jre-alpine");

        assertThat(check.status()).isEqualTo(TemurinImageStatus.OUTDATED);
        assertThat(check.currentVersion()).isEqualTo("21.0.5+11");
        assertThat(check.latestVersion()).isEqualTo("21.0.6+7");
        assertThat(check.recommendedImage()).isEqualTo("eclipse-temurin:21.0.6_7-jre-alpine");
    }

    @Test
    void reportsUpToDatePinnedImage() {
        when(adoptiumClient.latestVersion(21)).thenReturn(Optional.of("21.0.6+7"));

        TemurinImageCheck check = singleCheck("FROM eclipse-temurin:21.0.6_7-jre");

        assertThat(check.status()).isEqualTo(TemurinImageStatus.UP_TO_DATE);
        assertThat(check.recommendedImage()).isNull();
    }

    @Test
    void reportsFloatingTagWithPinnedRecommendation() {
        when(adoptiumClient.latestVersion(17)).thenReturn(Optional.of("17.0.14+7"));

        TemurinImageCheck check = singleCheck("FROM eclipse-temurin:17-jre");

        assertThat(check.status()).isEqualTo(TemurinImageStatus.FLOATING_TAG);
        assertThat(check.recommendedImage()).isEqualTo("eclipse-temurin:17.0.14_7-jre");
    }

    @Test
    void reportsUnknownVersionWithoutCallingAdoptium() {
        TemurinImageCheck check = singleCheck("FROM eclipse-temurin:latest");

        assertThat(check.status()).isEqualTo(TemurinImageStatus.UNKNOWN_VERSION);
        verifyNoInteractions(adoptiumClient);
    }

    @Test
    void asksAdoptiumOncePerFeatureVersion() {
        when(adoptiumClient.latestVersion(anyInt())).thenReturn(Optional.of("21.0.6+7"));

        TemurinCheckReport report = checkService.check("""
                FROM eclipse-temurin:21-jdk AS build
                FROM eclipse-temurin:21.0.5_11-jre
                FROM nginx:1.27
                """);

        verify(adoptiumClient, times(1)).latestVersion(21);
        assertThat(report.temurinImages()).hasSize(2);
        assertThat(report.otherBaseImages()).containsExactly("nginx:1.27");
    }

    @ParameterizedTest(name = "{0} older than {1}: {2}")
    @CsvSource({
            "21.0.5+11,   21.0.6+7,    true",
            "21.0.6+7,    21.0.6+9,    true",
            "21.0.6+7,    21.0.6+7,    false",
            "21.0.5+11,   21.0.5.1+3,  true",
            "21.0.6+7,    21.0.5+11,   false"
    })
    void comparesVersionBeforeBuildNumber(String version, String other, boolean expectedOlder) {
        assertThat(TemurinImageCheckService.isOlder(version, other)).isEqualTo(expectedOlder);
    }

    private TemurinImageCheck singleCheck(String dockerfile) {
        TemurinCheckReport report = checkService.check(dockerfile);
        assertThat(report.temurinImages()).hasSize(1);
        return report.temurinImages().getFirst();
    }
}
