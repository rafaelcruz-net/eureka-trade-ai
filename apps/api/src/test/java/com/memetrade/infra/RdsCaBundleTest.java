package com.memetrade.infra;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 261201-mainnet-beta-launch U1 (SP-17, NFR2.3): the RDS CA bundle of the verify-full connection is versioned in the
 * build context of each image (api, TxSigner, db-bootstrap), the three copies have the pinned SHA-256, and each
 * Dockerfile copies it and checks that same hash with {@code sha256sum -c} (a changed bundle fails the build).
 *
 * <p>Bundle downloaded on 2026-12-01 from {@code https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem}.
 * Replacing it (NFR6.2, runbook {@code docs/runbooks/rds-ca-bundle.md}) changes this constant and the three
 * Dockerfiles in the same commit.
 */
@Tag("u1")
class RdsCaBundleTest {

    static final String PINNED_SHA256 = "90a6f1a7978a1b1b096dca6c57511ca48d3b8cf052f8e704baf358f34ea2f21b";

    private static final Path ROOT = Path.of("..", "..");

    /** Bundle copy and the path inside its image, per build context. */
    private record Image(String context, String pathInImage) {

        Path bundle() {
            return ROOT.resolve(context).resolve("rds").resolve("global-bundle.pem");
        }

        Path dockerfile() {
            return ROOT.resolve(context).resolve("Dockerfile");
        }
    }

    private static final List<Image> IMAGES = List.of(
            new Image("apps/api", "/app/rds/global-bundle.pem"),
            new Image("apps/txsigner", "/app/rds/global-bundle.pem"),
            new Image("infra/postgres/bootstrap", "/bootstrap/rds/global-bundle.pem"));

    @Test
    void theThreeCopiesExistAndHaveThePinnedHash() throws IOException {
        for (Image image : IMAGES) {
            assertThat(image.bundle()).as(image.context()).isRegularFile();
            assertThat(sha256(Files.readAllBytes(image.bundle())))
                    .as(image.context())
                    .isEqualTo(PINNED_SHA256);
        }
    }

    @Test
    void theBundleIsAPemListOfCertificatesWithLfLineEndings() throws IOException {
        String bundle = Files.readString(IMAGES.get(0).bundle(), StandardCharsets.US_ASCII);

        assertThat(bundle).startsWith("-----BEGIN CERTIFICATE-----").doesNotContain("\r");
        assertThat(count(bundle, "-----BEGIN CERTIFICATE-----"))
                .isEqualTo(count(bundle, "-----END CERTIFICATE-----"))
                .isGreaterThan(1);
        assertThat(bundle).doesNotContain("PRIVATE KEY");
    }

    @Test
    void everyDockerfileCopiesTheBundleAndChecksThePinnedHash() throws IOException {
        for (Image image : IMAGES) {
            String dockerfile = Files.readString(image.dockerfile(), StandardCharsets.UTF_8);

            assertThat(dockerfile)
                    .as(image.context())
                    .contains("COPY rds/global-bundle.pem " + image.pathInImage() + "\n")
                    .contains("RUN echo \"" + PINNED_SHA256 + "  " + image.pathInImage() + "\" | sha256sum -c -\n");
            assertThat(pinnedHashes(dockerfile)).as(image.context()).containsOnly(PINNED_SHA256);
        }
    }

    /** The check is on the bytes: one changed byte gives another hash, so the build of the image fails. */
    @Test
    void aChangedBundleNoLongerMatchesThePin() throws IOException {
        byte[] bundle = Files.readAllBytes(IMAGES.get(0).bundle());
        bundle[bundle.length / 2] ^= 1;

        assertThat(sha256(bundle)).isNotEqualTo(PINNED_SHA256);
    }

    private static List<String> pinnedHashes(String dockerfile) {
        Matcher matcher = Pattern.compile("RUN echo \"([0-9a-f]{64})  \\S+\" \\| sha256sum -c -")
                .matcher(dockerfile);
        List<String> hashes = new java.util.ArrayList<>();
        while (matcher.find()) {
            hashes.add(matcher.group(1));
        }
        assertThat(hashes).isNotEmpty();
        return hashes;
    }

    private static int count(String text, String token) {
        int count = 0;
        for (int at = text.indexOf(token); at >= 0; at = text.indexOf(token, at + 1)) {
            count++;
        }
        return count;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available in the JDK", e);
        }
    }
}
