package io.github.aivanci.vulnguard.osv.model;

/**
 * A package in an OSV ecosystem. For Maven, {@code name} is {@code groupId:artifactId}.
 */
public record OsvPackage(String ecosystem, String name) {
}
