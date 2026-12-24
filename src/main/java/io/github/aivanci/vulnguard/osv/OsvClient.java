package io.github.aivanci.vulnguard.osv;

import io.github.aivanci.vulnguard.http.RequestFactories;
import io.github.aivanci.vulnguard.osv.model.OsvBatchQueryRequest;
import io.github.aivanci.vulnguard.osv.model.OsvBatchQueryResponse;
import io.github.aivanci.vulnguard.osv.model.OsvQuery;
import io.github.aivanci.vulnguard.osv.model.OsvVulnerability;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * HTTP client for the OSV.dev API.
 *
 * @see <a href="https://google.github.io/osv.dev/api/">OSV API</a>
 */
@Component
public class OsvClient {

    private static final String QUERY_BATCH_PATH = "/v1/querybatch";
    private static final String VULNERABILITY_PATH = "/v1/vulns/{id}";

    private final RestClient restClient;

    public OsvClient(RestClient.Builder restClientBuilder, OsvProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .requestFactory(RequestFactories.withTimeouts(properties.connectTimeout(), properties.readTimeout()))
                .build();
    }

    /**
     * Checks many package versions in one request. OSV accepts up to 1000 queries per call.
     *
     * @return one result per query, in the same order as {@code queries}
     */
    public OsvBatchQueryResponse queryBatch(List<OsvQuery> queries) {
        return restClient.post()
                .uri(QUERY_BATCH_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new OsvBatchQueryRequest(queries))
                .retrieve()
                .body(OsvBatchQueryResponse.class);
    }

    /**
     * Fetches the full record of one vulnerability.
     *
     * @return the vulnerability, or empty if OSV does not know the ID
     */
    public Optional<OsvVulnerability> getVulnerability(String id) {
        try {
            return Optional.ofNullable(fetchVulnerability(id));
        } catch (HttpClientErrorException.NotFound notFound) {
            return Optional.empty();
        }
    }

    private OsvVulnerability fetchVulnerability(String id) {
        return restClient.get()
                .uri(VULNERABILITY_PATH, id)
                .retrieve()
                .body(OsvVulnerability.class);
    }
}
