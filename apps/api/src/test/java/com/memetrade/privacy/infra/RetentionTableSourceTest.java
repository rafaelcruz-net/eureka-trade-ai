package com.memetrade.privacy.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.RetentionItem;
import com.memetrade.identity.api.RetentionTableSource;
import com.memetrade.identity.domain.legal.LegalSettings;
import com.memetrade.identity.infra.LegalConfig;
import com.memetrade.identity.infra.TermsCatalog;
import com.memetrade.identity.infra.TermsProperties;
import com.memetrade.privacy.domain.RetentionCatalog;
import com.memetrade.privacy.domain.RetentionRule;
import com.memetrade.shared.retention.RetentionAnchor;
import com.memetrade.shared.retention.RetentionEnforcerDeclaration;
import com.memetrade.shared.retention.RetentionTerm;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Passo 8 of u2-retention (BR2.9, J5, F6; tests written after this layer): the Privacy module registers its
 * implementation of the retention port, which wins over the default of Identity and serves the rows of its catalog in
 * their order.
 */
@Tag("u2-retention")
class RetentionTableSourceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-28T12:00:00Z"), ZoneOffset.UTC);

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withBean(TermsCatalog.class, RetentionTableSourceTest::catalog)
            .withUserConfiguration(PrivacyRetentionTableSource.class, LegalConfig.class);

    @Test
    void thePrivacySourceWinsAndTheDefaultOfIdentityIsNotCreated() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(RetentionTableSource.class);
            assertThat(context.getBean(RetentionTableSource.class)).isInstanceOf(PrivacyRetentionTableSource.class);
            assertThat(context).doesNotHaveBean("catalogRetentionTableSource");
        });
    }

    @Test
    void itServesTheRowsOfTheCatalogInTheirOrderNotTheTableOfTheLegalCatalog() {
        runner.run(context -> assertThat(
                        context.getBean(RetentionTableSource.class).itemsOf("v2"))
                .containsExactlyElementsOf(RetentionCatalog.rulesOf("v2").stream()
                        .map(RetentionRule::toItem)
                        .toList())
                .extracting(RetentionItem::dataItem)
                .doesNotContain("Dado de teste A"));
    }

    /** 261221-site-comercial U2 (BR3.1, BR3.3): the request for an invite is only in the table of v5 on. */
    @Test
    void theTableOfV4HasTwentyTwoRowsAndTheOneOfV5AddsTheRequestForAnInvite() {
        PrivacyRetentionTableSource source = source();
        RetentionItem request =
                RetentionCatalog.find("WAITLIST_REQUEST").orElseThrow().toItem();

        assertThat(source.itemsOf("v3")).hasSize(22).doesNotContain(request);
        assertThat(source.itemsOf("v4")).hasSize(22).doesNotContain(request);
        assertThat(source.itemsOf("v5")).hasSize(23).endsWith(request);
        assertThat(source.itemsOf("v5").subList(0, 22)).isEqualTo(source.itemsOf("v4"));
    }

    /** 261229-cadastro-usuario U3 (NFR2.2), written before the rows: the registration is only in the table of v6 on. */
    @Test
    void theTableOfV6IsTheOneOfV5PlusTheFiveRowsOfTheRegistration() {
        PrivacyRetentionTableSource source = source();

        List<RetentionItem> v6 = source.itemsOf("v6");

        assertThat(v6).hasSize(28);
        assertThat(v6.subList(0, 23)).isEqualTo(source.itemsOf("v5"));
        assertThat(v6.subList(23, 28))
                .extracting(RetentionItem::dataItem)
                .containsExactly(
                        "Cadastro (nome, e-mail, país, data de nascimento e CPF)",
                        "E-mail do convite",
                        "Cadastro recusado",
                        "Bloqueio da conta e motivo",
                        "Motivo de correção e de desbloqueio");
        assertThat(source.itemsOf("v5")).doesNotContainAnyElementsOf(v6.subList(23, 28));
    }

    @Test
    void itStartsWithOrWithoutDeclarationsOfPurges() {
        runner.withBean(
                        "sessionPurgeDeclaration",
                        RetentionEnforcerDeclaration.class,
                        () -> RetentionEnforcerDeclaration.of(
                                "sessionPurge", RetentionTerm.days(30), RetentionAnchor.ENDED))
                .run(context -> assertThat(
                                context.getBean(RetentionTableSource.class).itemsOf("v4"))
                        .hasSize(22));
    }

    @Test
    void theItemsOfAVersionAreTheSameImmutableListOnEveryCall() {
        PrivacyRetentionTableSource source = source();

        for (String version : List.of("v4", "v5")) {
            List<RetentionItem> items = source.itemsOf(version);
            assertThat(items).as(version).isEqualTo(source.itemsOf(version));
            assertThatThrownBy(items::clear).as(version).isInstanceOf(UnsupportedOperationException.class);
        }
    }

    private static PrivacyRetentionTableSource source() {
        return new PrivacyRetentionTableSource(new org.springframework.beans.factory.support.StaticListableBeanFactory()
                .getBeanProvider(RetentionEnforcerDeclaration.class));
    }

    private static TermsCatalog catalog() {
        return new TermsCatalog(
                new PathMatchingResourcePatternResolver(),
                new TermsProperties("classpath:terms-test/reviewed/"),
                LegalSettings.defaults(),
                CLOCK);
    }
}
