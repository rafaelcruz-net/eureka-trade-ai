package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.legal.IgnoredVersion;
import com.memetrade.identity.domain.legal.LegalActivation;
import com.memetrade.identity.domain.legal.LegalSettings;
import com.memetrade.identity.domain.legal.LegalVersion;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * v4 (261221-textos-legais) was the text of the launch, for 2027-01-01. 261221-site-comercial put v5 in force on
 * 2026-12-22, before that date, so v4 is never in force: with the REAL catalog it keeps its review and its date, has no
 * mark, and on no date it is current, listed or found, not even after 2027-01-01. The change of version, the refused
 * acceptance of v4 and the new acceptance are in {@link TermsV5ActivationTest}.
 */
@Tag("u1-legal-documents")
class TermsV4ActivationTest {

    private static final String CATALOG = "classpath:terms/";
    private static final Instant V4_EFFECTIVE = Instant.parse("2027-01-01T00:00:00Z");

    @Test
    void v4KeepsItsReviewAndItsDateWithoutTheMark() {
        LegalVersion v4 = LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), CATALOG).stream()
                .map(LegalCatalogReader.LoadedVersion::legal)
                .filter(version -> version.version().equals("v4"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("the real catalog has no v4"));

        assertThat(v4.markedCurrent()).isFalse();
        assertThat(v4.legacy()).isFalse();
        assertThat(v4.reviewed()).isTrue();
        assertThat(v4.effectiveAt()).isEqualTo(V4_EFFECTIVE);
        assertThat(v4.legalReviewedAt()).isEqualTo(LocalDate.parse("2026-12-21"));
        assertThat(v4.legalReviewedBy()).isEqualTo("Rafael Cruz (fundador, Cubo Tecnologia)");
    }

    @Test
    void beforeItsDateV4IsIgnoredAsFuture() {
        assertThat(catalogAt(Instant.parse("2026-12-31T23:59:59Z")).active().ignored())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(Tuple.tuple("v4", LegalActivation.FUTURE));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"2026-12-22T00:00:00Z", "2026-12-31T23:59:59Z", "2027-01-01T00:00:00Z", "2028-01-01T00:00:00Z"})
    void v4IsNeverInForceNorListedBecauseV5CameFirst(String now) {
        TermsCatalog catalog = catalogAt(Instant.parse(now));

        assertThat(catalog.current().version()).isEqualTo("v5");
        assertThat(catalog.find("v4")).isEmpty();
        assertThat(catalog.active().history())
                .extracting(LegalVersion::version)
                .containsExactlyElementsOf(List.of("v5", "v3", "v1"));
    }

    private static TermsCatalog catalogAt(Instant now) {
        return new TermsCatalog(
                new PathMatchingResourcePatternResolver(),
                new TermsProperties(CATALOG),
                LegalSettings.defaults(),
                Clock.fixed(now, ZoneOffset.UTC));
    }
}
