package io.github.aivanci.vulnguard.scan;

import io.github.aivanci.vulnguard.maven.MavenDependency;
import io.github.aivanci.vulnguard.osv.model.OsvAffected;
import io.github.aivanci.vulnguard.osv.model.OsvEvent;
import io.github.aivanci.vulnguard.osv.model.OsvRange;
import io.github.aivanci.vulnguard.osv.model.OsvVulnerability;
import org.apache.maven.artifact.versioning.ComparableVersion;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Finds the version that fixes a vulnerability for a specific dependency version.
 *
 * <p>One advisory often lists several ranges, one per release line (for example 5.3.x, 6.0.x
 * and 6.1.x). The useful answer is the fix in the line the dependency is on, so the resolver
 * picks the range that contains the dependency's version. Versions are compared with Maven's
 * own ordering rules.
 */
@Component
public class FixedVersionResolver {

    private static final String ECOSYSTEM_RANGE = "ECOSYSTEM";
    private static final String BEGINNING_OF_TIME = "0";

    public Optional<String> findFixedVersion(OsvVulnerability vulnerability, MavenDependency dependency) {
        String packageName = dependency.groupId() + ":" + dependency.artifactId();
        ComparableVersion version = new ComparableVersion(dependency.version());

        return vulnerability.affected().stream()
                .filter(affected -> isSamePackage(affected, packageName))
                .flatMap(affected -> affected.ranges().stream())
                .filter(range -> ECOSYSTEM_RANGE.equals(range.type()))
                .map(range -> fixedVersionInRange(range, version))
                .flatMap(Optional::stream)
                .findFirst();
    }

    /**
     * Walks the range's events in order. Each {@code introduced} opens a vulnerable interval and
     * the next {@code fixed} closes it. Returns the {@code fixed} of the interval containing the version.
     */
    private static Optional<String> fixedVersionInRange(OsvRange range, ComparableVersion version) {
        ComparableVersion introduced = null;
        for (OsvEvent event : range.events()) {
            if (event.introduced() != null) {
                introduced = toVersion(event.introduced());
            } else if (event.fixed() != null && introduced != null) {
                if (isWithin(version, introduced, new ComparableVersion(event.fixed()))) {
                    return Optional.of(event.fixed());
                }
                introduced = null;
            }
        }
        return Optional.empty();
    }

    private static boolean isWithin(ComparableVersion version, ComparableVersion introduced, ComparableVersion fixed) {
        return version.compareTo(introduced) >= 0 && version.compareTo(fixed) < 0;
    }

    private static ComparableVersion toVersion(String introduced) {
        return BEGINNING_OF_TIME.equals(introduced) ? new ComparableVersion("0") : new ComparableVersion(introduced);
    }

    private static boolean isSamePackage(OsvAffected affected, String packageName) {
        return affected.packageInfo() != null && packageName.equals(affected.packageInfo().name());
    }
}
