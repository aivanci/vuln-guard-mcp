package io.github.aivanci.vulnguard.osv.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * One affected package and the version ranges in which it is vulnerable.
 */
public record OsvAffected(
        @JsonProperty("package") OsvPackage packageInfo,
        List<OsvRange> ranges) {

    public OsvAffected {
        ranges = ranges == null ? List.of() : List.copyOf(ranges);
    }
}
