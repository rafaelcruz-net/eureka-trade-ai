package com.memetrade.shared.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** 261201-mainnet-beta-launch U1 (SP-17): NFR2.1 (verify-full and an absolute sslrootcert), NFR2.4 and NFR2.5. */
@Tag("u1")
class DatabaseTlsTest {

    private static final String BASE = "jdbc:postgresql://db.internal:5432/memetrade";
    private static final String CLOUD = BASE + "?sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem";

    @Test
    void withoutTheRequirementAnyUrlIsAccepted() {
        for (String url : List.of(BASE, BASE + "?sslmode=disable", "", "not a url")) {
            assertThatCode(() -> DatabaseTls.check(url, false)).as(url).doesNotThrowAnyException();
        }
        assertThatCode(() -> DatabaseTls.check(null, false)).doesNotThrowAnyException();
    }

    @Test
    void theCloudUrlIsAccepted() {
        assertThatCode(() -> DatabaseTls.check(CLOUD, true)).doesNotThrowAnyException();
        assertThatCode(() -> DatabaseTls.check(
                        BASE + "?sslrootcert=%2Fapp%2Frds%2Fglobal-bundle.pem&ApplicationName=api&sslmode=verify-full",
                        true))
                .doesNotThrowAnyException();
    }

    @Test
    void aUrlWithoutSslModeIsRefusedNamingTheParameter() {
        assertThatThrownBy(() -> DatabaseTls.check(BASE, true))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no sslmode parameter")
                .hasMessageContaining("MEMETRADE_DB_TLS_REQUIRED");
        assertThatThrownBy(() -> DatabaseTls.check(BASE + "?sslrootcert=/app/rds/global-bundle.pem", true))
                .hasMessageContaining("no sslmode parameter");
    }

    @Test
    void aWeakerSslModeIsRefused() {
        for (String mode : List.of("require", "verify-ca", "prefer", "disable", "VERIFY-FULL")) {
            assertThatThrownBy(() -> DatabaseTls.check(
                            BASE + "?sslmode=" + mode + "&sslrootcert=/app/rds/global-bundle.pem", true))
                    .as(mode)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("sslmode parameter of the database URL must be verify-full");
        }
        // The driver keeps the last value of a repeated parameter, and so does the check.
        assertThatThrownBy(() -> DatabaseTls.check(CLOUD + "&sslmode=disable", true))
                .hasMessageContaining("must be verify-full");
    }

    @Test
    void aMissingOrRelativeRootCertificateIsRefused() {
        assertThatThrownBy(() -> DatabaseTls.check(BASE + "?sslmode=verify-full", true))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no sslrootcert parameter");
        assertThatThrownBy(() -> DatabaseTls.check(BASE + "?sslmode=verify-full&sslrootcert=", true))
                .hasMessageContaining("no sslrootcert parameter");
        assertThatThrownBy(
                        () -> DatabaseTls.check(BASE + "?sslmode=verify-full&sslrootcert=rds/global-bundle.pem", true))
                .hasMessageContaining("sslrootcert parameter of the database URL must be an absolute path");
    }

    @Test
    void aMissingUrlIsRefusedWhenRequired() {
        assertThatThrownBy(() -> DatabaseTls.check(null, true))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("spring.datasource.url is not set");
        assertThatThrownBy(() -> DatabaseTls.check("  ", true))
                .hasMessageContaining("spring.datasource.url is not set");
    }

    /** NFR2.4: the refusal never repeats the URL, its host, the user or the password. */
    @Test
    void theMessageNeverContainsTheUrlNorTheCredentials() {
        String withCredentials = "jdbc:postgresql://db.internal:5432/memetrade?user=memetrade_app&password=secret"
                + "&sslmode=require&sslrootcert=/app/rds/global-bundle.pem";
        for (String url : List.of(withCredentials, "jdbc:postgresql://memetrade_app:secret@db.internal/memetrade")) {
            assertThatThrownBy(() -> DatabaseTls.check(url, true))
                    .as(url)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageNotContaining("secret")
                    .hasMessageNotContaining("db.internal")
                    .hasMessageNotContaining("memetrade_app")
                    .hasMessageNotContaining("jdbc:");
        }
    }
}
