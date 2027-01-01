package com.memetrade.privacy.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.privacy.domain.request.AccessSummary;
import com.memetrade.privacy.domain.request.AccessSummary.CopiedRegistration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 261229-cadastro-usuario U6, Step 7, written before the code (BR5.1; NFR1.2, NFR8.8): the three cases of the
 * registration in the stored copy, and the reader of the previous image over the new text.
 */
class AccessSummaryRegistrationTest {

    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");
    private static final CopiedRegistration.Present PRESENT = new CopiedRegistration.Present(
            "Pessoa de Teste",
            "pessoa@example.test",
            "BR",
            LocalDate.parse("1990-05-17"),
            Optional.of("***.123.456-**"));

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void thePresentRegistrationIsAnObjectWithTheFiveFields() throws Exception {
        String text = AccessSummaryJson.write(with(PRESENT));

        assertThat(json.readTree(text).get("registration")).isEqualTo(json.readTree("""
                        {"fullName":"Pessoa de Teste","email":"pessoa@example.test","country":"BR",
                         "birthDate":"1990-05-17","cpfMasked":"***.123.456-**"}
                        """));
        assertThat(AccessSummaryJson.read(text)).isEqualTo(with(PRESENT));

        CopiedRegistration abroad = new CopiedRegistration.Present(
                "Pessoa de Teste", "pessoa@example.test", "PT", LocalDate.parse("1990-05-17"), Optional.empty());
        assertThat(AccessSummaryJson.read(AccessSummaryJson.write(with(abroad))))
                .isEqualTo(with(abroad));
    }

    @Test
    void whoHasNoneIsNullAndAnOldCopySaysNothing() throws Exception {
        String none = AccessSummaryJson.write(with(new CopiedRegistration.None()));
        String old = AccessSummaryJson.write(with(new CopiedRegistration.NotSaid()));

        JsonNode noneNode = json.readTree(none);
        assertThat(noneNode.has("registration")).isTrue();
        assertThat(noneNode.get("registration").isNull()).isTrue();
        assertThat(json.readTree(old).has("registration")).isFalse();
        assertThat(AccessSummaryJson.read(none).registration()).isInstanceOf(CopiedRegistration.None.class);
        assertThat(AccessSummaryJson.read(old).registration()).isInstanceOf(CopiedRegistration.NotSaid.class);
    }

    /** NFR8.8: the previous image reads each field by its name, so the new one does not get in its way. */
    @Test
    void thePreviousReaderAcceptsTheNewCopy() throws Exception {
        JsonNode root = json.readTree(AccessSummaryJson.write(with(PRESENT)));

        for (String field : List.of(
                "walletMasked",
                "provider",
                "accountCreatedAt",
                "lastLoginAt",
                "acceptedVersions",
                "botCount",
                "paperOrderCount",
                "feedbackCount",
                "requests")) {
            assertThat(root.has(field)).as(field).isTrue();
        }
        assertThat(root.size()).isEqualTo(10);
    }

    @Test
    void neitherTheStandardTextNorAFailureShowsAValue() {
        assertThat(with(PRESENT).toString()).doesNotContain("Pessoa", "example.test", "1990", "123.456");

        String broken = AccessSummaryJson.write(with(PRESENT)).replace("1990-05-17", "17 de maio");
        assertThatThrownBy(() -> AccessSummaryJson.read(broken))
                .isInstanceOf(IllegalStateException.class)
                .hasNoCause()
                .hasMessageNotContaining("maio");
    }

    private static AccessSummary with(CopiedRegistration registration) {
        return new AccessSummary(
                "Abcd…wxyz", "PHANTOM", CREATED, Optional.empty(), List.of(), 0, 0, 0, List.of(), registration);
    }
}
