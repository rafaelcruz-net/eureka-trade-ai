package com.memetrade.shared.config;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 261201-mainnet-beta-launch U1 (SP-17, NFR2.1, NFR2.4): the one rule of the TLS-verified connection to the database.
 * When it is required, the JDBC URL must set {@code sslmode=verify-full} and {@code sslrootcert=} with an absolute path
 * (the RDS CA bundle baked in the image, {@code /app/rds/global-bundle.pem}). When it is not required (local Compose and
 * CI) every URL is accepted.
 *
 * <p>The error names the missing parameter and NEVER repeats the URL, the user or the password. A pure function: the
 * {@link DatabaseTlsEnvironmentPostProcessor} calls it before any bean, {@code DataSource} or Liquibase exists.
 */
public final class DatabaseTls {

    /** The variable that turns the rule on; mandatory and {@code true} in the production profile. */
    public static final String REQUIRED_VARIABLE = "MEMETRADE_DB_TLS_REQUIRED";

    static final String VERIFY_FULL = "verify-full";

    private DatabaseTls() {}

    /**
     * @param url the effective JDBC URL of the process ({@code spring.datasource.url})
     * @param required whether the connection must be TLS-verified
     * @throws IllegalStateException naming the missing or wrong parameter, without the URL or any credential
     */
    public static void check(String url, boolean required) {
        if (!required) {
            return;
        }
        if (url == null || url.isBlank()) {
            throw refused("spring.datasource.url is not set");
        }
        Map<String, String> parameters = parameters(url);
        String sslMode = parameters.get("sslmode");
        if (sslMode == null) {
            throw refused("the database URL has no sslmode parameter; it must be sslmode=" + VERIFY_FULL);
        }
        if (!VERIFY_FULL.equals(sslMode)) {
            throw refused("the sslmode parameter of the database URL must be " + VERIFY_FULL);
        }
        String rootCert = parameters.get("sslrootcert");
        if (rootCert == null || rootCert.isBlank()) {
            throw refused("the database URL has no sslrootcert parameter; it must point to the RDS CA bundle");
        }
        if (!rootCert.startsWith("/")) {
            throw refused("the sslrootcert parameter of the database URL must be an absolute path");
        }
    }

    /** Query parameters of the URL; a repeated key keeps its last value, as the PostgreSQL driver does. */
    static Map<String, String> parameters(String url) {
        Map<String, String> parameters = new HashMap<>();
        int query = url.indexOf('?');
        if (query < 0) {
            return parameters;
        }
        for (String pair : url.substring(query + 1).split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int equals = pair.indexOf('=');
            String key = equals < 0 ? pair : pair.substring(0, equals);
            String value = equals < 0 ? "" : pair.substring(equals + 1);
            parameters.put(decode(key), decode(value));
        }
        return parameters;
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException malformed) {
            // A malformed escape is kept as written: it can only fail the check, never pass it by accident.
            return value;
        }
    }

    private static IllegalStateException refused(String reason) {
        return new IllegalStateException("A TLS-verified database connection is required (" + REQUIRED_VARIABLE + "): "
                + reason + ". The process does not start.");
    }
}
