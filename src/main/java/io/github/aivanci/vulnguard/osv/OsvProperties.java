package io.github.aivanci.vulnguard.osv;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Connection settings for the OSV.dev API.
 *
 * @param baseUrl        OSV API root, for example {@code https://api.osv.dev}
 * @param connectTimeout maximum time to open a connection
 * @param readTimeout    maximum time to wait for a response
 */
@ConfigurationProperties("vuln-guard.osv")
public record OsvProperties(
        String baseUrl,
        Duration connectTimeout,
        Duration readTimeout) {
}
