package com.memetrade.txsigner.infra;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

/** 261201-mainnet-beta-launch U1 (SP-17): NFR2.1, NFR2.4 and NFR2.5 for the TxSigner URL (schema txsigner). */
class DatabaseTlsTest {

    private static final String BASE = "jdbc:postgresql://db.internal:5432/memetrade?currentSchema=txsigner";
    private static final String CLOUD = BASE + "&sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem";

    @Test
    void withoutTheRequirementAnyUrlIsAccepted() {
        for (String url : List.of(BASE, BASE + "&sslmode=disable", "")) {
            assertThatCode(() -> DatabaseTls.check(url, false)).as(url).doesNotThrowAnyException();
        }
        assertThatCode(() -> DatabaseTls.check(null, false)).doesNotThrowAnyException();
    }

    @Test
    void theCloudUrlIsAccepted() {
        assertThatCode(() -> DatabaseTls.check(CLOUD, true)).doesNotThrowAnyException();
    }

    @Test
    void aUrlWithoutSslModeIsRefusedNamingTheParameter() {
        assertThatThrownBy(() -> DatabaseTls.check(BASE, true))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no sslmode parameter")
                .hasMessageContaining("MEMETRADE_DB_TLS_REQUIRED");
    }

    @Test
    void aWeakerSslModeIsRefused() {
        for (String mode : List.of("require", "verify-ca", "disable")) {
            assertThatThrownBy(() -> DatabaseTls.check(
                            BASE + "&sslmode=" + mode + "&sslrootcert=/app/rds/global-bundle.pem", true))
                    .as(mode)
                    .hasMessageContaining("must be verify-full");
        }
        assertThatThrownBy(() -> DatabaseTls.check(CLOUD + "&sslmode=require", true))
                .hasMessageContaining("must be verify-full");
    }

    @Test
    void aMissingOrRelativeRootCertificateIsRefused() {
        assertThatThrownBy(() -> DatabaseTls.check(BASE + "&sslmode=verify-full", true))
                .hasMessageContaining("no sslrootcert parameter");
        assertThatThrownBy(() -> DatabaseTls.check(BASE + "&sslmode=verify-full&sslrootcert=global-bundle.pem", true))
                .hasMessageContaining("must be an absolute path");
        assertThatThrownBy(() -> DatabaseTls.check(null, true))
                .hasMessageContaining("spring.datasource.url is not set");
    }

    /** NFR2.4: the refusal never repeats the URL, its host, the user or the password. */
    @Test
    void theMessageNeverContainsTheUrlNorTheCredentials() {
        String url = BASE + "&user=txsigner_app&password=secret&sslmode=require";

        assertThatThrownBy(() -> DatabaseTls.check(url, true))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("secret")
                .hasMessageNotContaining("txsigner_app")
                .hasMessageNotContaining("db.internal")
                .hasMessageNotContaining("jdbc:");
    }
}
