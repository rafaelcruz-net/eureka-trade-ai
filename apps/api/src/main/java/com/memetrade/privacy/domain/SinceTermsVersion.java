package com.memetrade.privacy.domain;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * From which version of the legal texts a retention row is part of the policy (261221-site-comercial U1, BR3.5): always,
 * from the next version (not named yet, so the row is in no table of today), or from a named version on. The conformance
 * with the purges never looks at it: a row that is still out of the texts already has its purge checked.
 */
public record SinceTermsVersion(Kind kind, Optional<String> version) {

    public enum Kind {
        ALWAYS,
        NEXT_VERSION,
        NAMED_VERSION
    }

    private static final Pattern VERSION = Pattern.compile("v([1-9]\\d{0,5})");

    public SinceTermsVersion {
        if ((kind == Kind.NAMED_VERSION) != version.isPresent()) {
            throw new IllegalArgumentException("Only NAMED_VERSION has a version");
        }
        version.ifPresent(SinceTermsVersion::number);
    }

    public static SinceTermsVersion always() {
        return new SinceTermsVersion(Kind.ALWAYS, Optional.empty());
    }

    public static SinceTermsVersion nextVersion() {
        return new SinceTermsVersion(Kind.NEXT_VERSION, Optional.empty());
    }

    public static SinceTermsVersion named(String version) {
        return new SinceTermsVersion(Kind.NAMED_VERSION, Optional.of(version));
    }

    /** True when the row is in the table of {@code termsVersion}, for example {@code v4}. */
    public boolean covers(String termsVersion) {
        return switch (kind) {
            case ALWAYS -> true;
            case NEXT_VERSION -> false;
            case NAMED_VERSION -> number(termsVersion) >= number(version.orElseThrow());
        };
    }

    private static int number(String version) {
        Matcher matcher = VERSION.matcher(version);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("A version of the texts is written like v4: " + version);
        }
        return Integer.parseInt(matcher.group(1));
    }
}
