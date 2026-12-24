package io.github.aivanci.vulnguard.osv.model;

import java.util.List;

/**
 * A version range, described as a list of events such as {@code introduced} and {@code fixed}.
 */
public record OsvRange(String type, List<OsvEvent> events) {

    public OsvRange {
        events = events == null ? List.of() : List.copyOf(events);
    }
}
