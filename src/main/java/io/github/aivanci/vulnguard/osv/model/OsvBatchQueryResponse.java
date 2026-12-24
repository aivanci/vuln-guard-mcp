package io.github.aivanci.vulnguard.osv.model;

import java.util.List;

/**
 * Response of {@code /v1/querybatch}. {@code results} has one entry per query, in the same order.
 */
public record OsvBatchQueryResponse(List<OsvBatchResult> results) {

    public OsvBatchQueryResponse {
        results = results == null ? List.of() : List.copyOf(results);
    }
}
