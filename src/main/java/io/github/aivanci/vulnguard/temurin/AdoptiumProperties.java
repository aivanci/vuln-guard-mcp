package io.github.aivanci.vulnguard.temurin;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Connection settings for the Adoptium API, which publishes Eclipse Temurin releases.
 *
 * @param baseUrl        API root, for example {@code https://api.adoptium.net}
 * @param connectTimeout maximum time to open a connection
 * @param readTimeout    maximum time to wait for a response
 */
@ConfigurationProperties("vuln-guard.adoptium")
public record AdoptiumProperties(
        String baseUrl,
        Duration connectTimeout,
        Duration readTimeout) {
}
