package io.github.aivanci.vulnguard.osv.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One range event. Exactly one of the fields is set.
 */
public record OsvEvent(
        String introduced,
        String fixed,
        @JsonProperty("last_affected") String lastAffected,
        String limit) {
}
