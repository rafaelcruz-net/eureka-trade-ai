package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.RetentionItem;
import com.memetrade.identity.api.RetentionTableSource;
import com.memetrade.identity.domain.legal.LegalSettings;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Passo 7 (BR1.8, J5): the default retention source of Identity is registered only when no other module registers
 * one; with another implementation registered, it wins and the default does not exist.
 */
@Tag("u1-legal-documents")
class RetentionTableSourceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-28T12:00:00Z"), ZoneOffset.UTC);
    private static final List<RetentionItem> OTHER =
            List.of(new RetentionItem("Pedido de titular", "Atender", "12 meses", "Apagar"));

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withBean(TermsCatalog.class, () -> catalog("classpath:terms-test/reviewed/"))
            .withUserConfiguration(LegalConfig.class);

    @Test
    void withoutAnotherSourceTheDefaultReturnsTheTableOfTheVersionAskedFor() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(RetentionTableSource.class);
            assertThat(context.getBean(RetentionTableSource.class)).isInstanceOf(CatalogRetentionTableSource.class);
            assertThat(context.getBean(RetentionTableSource.class).itemsOf("v2"))
                    .extracting(RetentionItem::dataItem)
                    .containsExactly("Dado de teste A", "Dado de teste B");
            assertThat(context.getBean(RetentionTableSource.class).itemsOf("v1"))
                    .as("the legacy v1 declares no table, and v2 is the current one")
                    .isEmpty();
        });
    }

    /** 261221-site-comercial U2 (BR3.3): a version that is not in force nor in the history has no table to show. */
    @Test
    void theDefaultRefusesAVersionThatIsNotInTheHistory() {
        RetentionTableSource source = new CatalogRetentionTableSource(catalog("classpath:terms-test/reviewed/"));

        assertThatThrownBy(() -> source.itemsOf("v9"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("v9");
        List<RetentionItem> table = source.itemsOf("v2");
        assertThatThrownBy(table::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * 261229-cadastro-usuario U3 (NFR2.5): v6 is in the real catalog and has a table, but without a registered review it
     * is not in the history, so the default source refuses it on a date after the one written in it.
     */
    @Test
    void theDefaultRefusesV6WhileItWaitsForTheLawyer() {
        TermsCatalog real = new TermsCatalog(
                new PathMatchingResourcePatternResolver(),
                new TermsProperties("classpath:terms/"),
                LegalSettings.defaults(),
                Clock.fixed(Instant.parse("2031-01-01T00:00:00Z"), ZoneOffset.UTC));
        RetentionTableSource source = new CatalogRetentionTableSource(real);

        assertThat(LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), "classpath:terms/"))
                .filteredOn(loaded -> loaded.legal().version().equals("v6"))
                .singleElement()
                .satisfies(loaded -> assertThat(loaded.legal().retention()).hasSize(28));
        assertThatThrownBy(() -> source.itemsOf("v6"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("v6");
        assertThat(source.itemsOf("v5")).hasSize(23);
    }

    @Test
    void anotherRegisteredSourceWinsAndTheDefaultIsNotCreated() {
        runner.withBean("privacyRetentionCatalog", RetentionTableSource.class, () -> version -> OTHER)
                .run(context -> {
                    assertThat(context).hasSingleBean(RetentionTableSource.class);
                    assertThat(context).doesNotHaveBean("catalogRetentionTableSource");
                    assertThat(context.getBean(RetentionTableSource.class).itemsOf("v2"))
                            .isEqualTo(OTHER);
                });
    }

    @Test
    void aLegacyCurrentVersionWithoutATableGivesAnEmptyTable() {
        new ApplicationContextRunner()
                .withBean(TermsCatalog.class, () -> catalog("classpath:terms-test/legacy-only/"))
                .withUserConfiguration(LegalConfig.class)
                .run(context -> assertThat(
                                context.getBean(RetentionTableSource.class).itemsOf("v1"))
                        .isEmpty());
    }

    private static TermsCatalog catalog(String location) {
        return new TermsCatalog(
                new PathMatchingResourcePatternResolver(),
                new TermsProperties(location),
                LegalSettings.defaults(),
                CLOCK);
    }
}
