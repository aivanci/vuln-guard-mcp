package io.github.aivanci.vulnguard.osv.model;

import java.util.List;

/**
 * Vulnerabilities found for one query. OSV omits {@code vulns} when there are none.
 */
public record OsvBatchResult(List<OsvVulnerabilityRef> vulns) {

    public OsvBatchResult {
        vulns = vulns == null ? List.of() : List.copyOf(vulns);
    }
}
