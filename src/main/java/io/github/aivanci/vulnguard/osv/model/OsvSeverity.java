package io.github.aivanci.vulnguard.osv.model;

/**
 * A severity score, for example type {@code CVSS_V3} with a CVSS vector string as score.
 */
public record OsvSeverity(String type, String score) {
}
