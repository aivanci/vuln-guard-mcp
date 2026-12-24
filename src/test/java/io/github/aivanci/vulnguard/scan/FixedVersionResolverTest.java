package io.github.aivanci.vulnguard.scan;

import io.github.aivanci.vulnguard.maven.MavenDependency;
import io.github.aivanci.vulnguard.osv.model.OsvAffected;
import io.github.aivanci.vulnguard.osv.model.OsvEvent;
import io.github.aivanci.vulnguard.osv.model.OsvPackage;
import io.github.aivanci.vulnguard.osv.model.OsvRange;
import io.github.aivanci.vulnguard.osv.model.OsvVulnerability;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FixedVersionResolverTest {

    private static final OsvPackage SPRING_WEB = new OsvPackage("Maven", "org.springframework:spring-web");

    private final FixedVersionResolver resolver = new FixedVersionResolver();

    @ParameterizedTest(name = "{0} is fixed in {1}")
    @CsvSource({
            "6.1.2,  6.1.4",
            "6.1.0,  6.1.4",
            "6.0.10, 6.0.17",
            "5.3.20, 5.3.32",
            "4.3.30, 5.3.32"
    })
    void picksFixFromTheReleaseLineOfTheDependency(String version, String expectedFix) {
        assertThat(resolver.findFixedVersion(springWebAdvisory(), springWeb(version))).contains(expectedFix);
    }

    @Test
    void returnsEmptyWhenVersionIsAlreadyFixed() {
        assertThat(resolver.findFixedVersion(springWebAdvisory(), springWeb("6.1.4"))).isEmpty();
    }

    @Test
    void ignoresRangesOfOtherPackages() {
        MavenDependency otherModule = new MavenDependency("org.springframework", "spring-core", "6.1.2", "compile");

        assertThat(resolver.findFixedVersion(springWebAdvisory(), otherModule)).isEmpty();
    }

    @Test
    void returnsEmptyWhenNoFixExists() {
        OsvVulnerability unfixed = advisoryWith(new OsvAffected(SPRING_WEB, List.of(range("6.1.0", null))));

        assertThat(resolver.findFixedVersion(unfixed, springWeb("6.1.2"))).isEmpty();
    }

    private static OsvVulnerability springWebAdvisory() {
        return advisoryWith(
                new OsvAffected(SPRING_WEB, List.of(range("6.1.0", "6.1.4"))),
                new OsvAffected(SPRING_WEB, List.of(range("6.0.0", "6.0.17"))),
                new OsvAffected(SPRING_WEB, List.of(range("0", "5.3.32"))));
    }

    private static OsvVulnerability advisoryWith(OsvAffected... affected) {
        return new OsvVulnerability("GHSA-test", "summary", null, List.of(), null, null,
                List.of(), List.of(affected), List.of(), null);
    }

    private static OsvRange range(String introduced, String fixed) {
        List<OsvEvent> events = fixed == null
                ? List.of(introducedEvent(introduced))
                : List.of(introducedEvent(introduced), fixedEvent(fixed));
        return new OsvRange("ECOSYSTEM", events);
    }

    private static OsvEvent introducedEvent(String version) {
        return new OsvEvent(version, null, null, null);
    }

    private static OsvEvent fixedEvent(String version) {
        return new OsvEvent(null, version, null, null);
    }

    private static MavenDependency springWeb(String version) {
        return new MavenDependency("org.springframework", "spring-web", version, "compile");
    }
}
