package io.github.aivanci.vulnguard.temurin;

public enum TemurinImageStatus {
    /** Pinned to the latest release of its Java feature version. */
    UP_TO_DATE,
    /** Pinned to an older release; newer security patches exist. */
    OUTDATED,
    /** Floating tag such as {@code 21-jre}; the release changes on every pull. */
    FLOATING_TAG,
    /** The tag does not say which release it is, or Adoptium has no release for it. */
    UNKNOWN_VERSION
}
