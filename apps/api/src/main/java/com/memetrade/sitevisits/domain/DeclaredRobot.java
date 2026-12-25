package com.memetrade.sitevisits.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Tells a robot that declares itself in the browser header (BR1.3). The list is fixed here. A missing header is a visit,
 * because only a robot that says it is one stays out. The text is only looked at, never kept.
 */
public final class DeclaredRobot {

    /** "bot" as part of "cubot" is the brand of a phone, not a robot. */
    private static final Pattern MARKS = Pattern.compile("(?<!cu)bot|crawler|spider|slurp|headless|lighthouse"
            + "|facebookexternalhit|inspectiontool|mediapartners-google");

    private DeclaredRobot() {}

    /** @param browserHeader the {@code User-Agent} of the call, or null when it has none */
    public static boolean declaredBy(String browserHeader) {
        return browserHeader != null
                && MARKS.matcher(browserHeader.toLowerCase(Locale.ROOT)).find();
    }
}
