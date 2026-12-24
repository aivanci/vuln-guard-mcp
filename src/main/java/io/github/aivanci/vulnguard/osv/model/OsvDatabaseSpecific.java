package io.github.aivanci.vulnguard.osv.model;

/**
 * Source-specific fields. GitHub advisories put a severity label here
 * ({@code LOW}, {@code MODERATE}, {@code HIGH}, {@code CRITICAL}).
 */
public record OsvDatabaseSpecific(String severity) {
}
