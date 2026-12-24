package io.github.aivanci.vulnguard.maven;

/**
 * Thrown when the given text is not a readable pom.xml.
 */
public class InvalidPomException extends RuntimeException {

    public InvalidPomException(String message, Throwable cause) {
        super(message, cause);
    }
}
