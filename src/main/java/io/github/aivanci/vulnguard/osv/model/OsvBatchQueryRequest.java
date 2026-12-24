package io.github.aivanci.vulnguard.osv.model;

import java.util.List;

public record OsvBatchQueryRequest(List<OsvQuery> queries) {
}
