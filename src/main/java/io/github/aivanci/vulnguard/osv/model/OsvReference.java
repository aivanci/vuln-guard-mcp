package io.github.aivanci.vulnguard.osv.model;

/**
 * A link related to the vulnerability, for example the advisory or the fix commit.
 */
public record OsvReference(String type, String url) {
}
