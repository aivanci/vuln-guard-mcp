package io.github.aivanci.vulnguard.maven;

import java.util.List;

/**
 * Direct dependencies of a POM, split into those with a known version and those without.
 */
public record PomDependencies(List<MavenDependency> resolved, List<UnresolvedDependency> unresolved) {

    public PomDependencies {
        resolved = List.copyOf(resolved);
        unresolved = List.copyOf(unresolved);
    }
}
