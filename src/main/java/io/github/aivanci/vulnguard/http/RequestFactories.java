package io.github.aivanci.vulnguard.http;

import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Builds HTTP request factories for the outgoing API clients.
 */
public final class RequestFactories {

    private RequestFactories() {
    }

    /**
     * JDK HTTP client with explicit timeouts. Forced to HTTP/1.1 to avoid the h2c upgrade attempt on
     * plain-HTTP test servers; the responses these clients fetch are small.
     */
    public static JdkClientHttpRequestFactory withTimeouts(Duration connectTimeout, Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(connectTimeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);
        return requestFactory;
    }
}
