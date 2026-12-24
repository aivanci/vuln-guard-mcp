package io.github.aivanci.vulnguard.temurin;

import io.github.aivanci.vulnguard.http.RequestFactories;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * HTTP client for the Adoptium API.
 *
 * @see <a href="https://api.adoptium.net/q/swagger-ui/">Adoptium API</a>
 */
@Component
public class AdoptiumClient {

    private static final String LATEST_ASSETS_PATH =
            "/v3/assets/latest/{featureVersion}/hotspot?os=linux&architecture=x64&image_type=jdk&vendor=eclipse";
    private static final String RELEASE_NAME_PREFIX = "jdk-";

    private static final ParameterizedTypeReference<List<AdoptiumRelease>> RELEASE_LIST = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;

    public AdoptiumClient(RestClient.Builder restClientBuilder, AdoptiumProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .requestFactory(RequestFactories.withTimeouts(properties.connectTimeout(), properties.readTimeout()))
                .build();
    }

    /**
     * Latest GA release of a Java feature version, for example {@code 21.0.5+11} for 21.
     *
     * @return the version, or empty if Adoptium has no release for that feature version
     */
    public Optional<String> latestVersion(int featureVersion) {
        List<AdoptiumRelease> releases = restClient.get()
                .uri(LATEST_ASSETS_PATH, featureVersion)
                .retrieve()
                .body(RELEASE_LIST);
        return Optional.ofNullable(releases).orElse(List.of()).stream()
                .map(AdoptiumRelease::releaseName)
                .filter(name -> name != null && name.startsWith(RELEASE_NAME_PREFIX))
                .map(name -> name.substring(RELEASE_NAME_PREFIX.length()))
                .findFirst();
    }
}
