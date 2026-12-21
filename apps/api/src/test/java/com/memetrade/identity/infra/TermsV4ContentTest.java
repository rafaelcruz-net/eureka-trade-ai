package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.legal.LegalSection;
import com.memetrade.identity.domain.legal.LegalText;
import com.memetrade.identity.domain.legal.LegalVersion;
import com.memetrade.identity.infra.LegalCatalogReader.LoadedVersion;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * 261221-textos-legais, Step 4, written BEFORE the texts of v4 (FR2, FR3, FR4, NFR3): the terms and the privacy policy
 * of v4 name Cubo Tecnologia as the controller, with its CNPJ, its address and the contact e-mail; the terms state the
 * minimum age, the Brazilian law and the forum of the user's domicile, and carry the sections of limitation of
 * liability, suspension and closing (with the withdrawal always available), intellectual property and changes; the
 * policy lists every right of art. 18 of the LGPD (portability through the "outro" request type, complaint to the
 * ANPD), names the operators and the international transfer and describes the browser storage and the deletion of the
 * feedback at the anonymization; no file of v4 says "MemeTrade Analytics", promises profit or asks for the secret
 * phrase; the summaries have 5 to 7 topics and the retention table of v4 equals the one of v3.
 */
@Tag("u1-legal-documents")
class TermsV4ContentTest {

    private static final String CATALOG = "classpath:terms/";
    private static final List<String> TEXT_FILES = List.of(
            "terms.txt", "risk-notice.txt", "privacy.txt", "terms-summary.txt", "privacy-summary.txt", "retention.tsv");

    @Test
    void theTermsAndThePolicyNameTheControllerWithItsCnpjAndAddress() {
        LegalVersion v4 = version("v4");

        for (String text : List.of(all(v4.terms()), all(v4.privacy()))) {
            assertThat(text)
                    .contains("cubo tecnologia")
                    .contains("55.534.251/0001-48")
                    .contains("rua dos macaxas, 130")
                    .contains("sao paulo, sp")
                    .contains("04282-000")
                    .contains("administrativo@cubotecnologia.com.br");
        }
    }

    @Test
    void thePolicyNamesTheDataProtectionOfficerAndItsEmail() {
        LegalSection officer = section(version("v4").privacy(), "encarregado-de-dados");
        String text = normalize(String.join(" ", officer.paragraphs()));

        assertThat(text).contains("admin").contains("administrativo@cubotecnologia.com.br");
        assertThat(section(version("v4").terms(), "contato").paragraphs())
                .anyMatch(paragraph -> paragraph.contains("administrativo@cubotecnologia.com.br"));
    }

    @Test
    void theTermsStateTheMinimumAgeTheBrazilianLawAndTheForumOfTheUsersDomicile() {
        String terms = all(version("v4").terms());

        assertThat(terms)
                .contains("18 anos")
                .contains("capacidade civil plena")
                .contains("lei brasileira")
                .contains("foro do seu domicilio")
                .contains("codigo de defesa do consumidor");
    }

    @Test
    void theTermsCarryTheNewSections() {
        LegalText terms = version("v4").terms();

        String liability = normalize(
                String.join(" ", section(terms, "limitacao-de-responsabilidade").paragraphs()));
        assertThat(liability)
                .contains("nao ha promessa de lucro")
                .contains("deteccao de fraude")
                .contains("rede solana")
                .contains("a lei nao permite excluir");

        String suspension = normalize(
                String.join(" ", section(terms, "suspensao-e-encerramento").paragraphs()));
        assertThat(suspension)
                .contains("suspender")
                .contains("encerrar")
                .contains("o saque para a sua carteira principal continua disponivel");

        assertThat(normalize(String.join(
                        " ", section(terms, "propriedade-intelectual").paragraphs())))
                .contains("software")
                .contains("marca");
        assertThat(normalize(String.join(
                        " ", section(terms, "mudancas-nestes-termos").paragraphs())))
                .contains("novo aceite")
                .contains("ver a carteira do bot e sacar");
    }

    @Test
    void thePolicyListsEveryRightOfTheLgpdWithPortabilityAndTheAnpd() {
        String rights = normalize(String.join(
                " ",
                section(version("v4").privacy(), "seus-direitos-e-como-pedir").paragraphs()));

        assertThat(rights)
                .contains("art. 18")
                .contains("confirmacao")
                .contains("acesso")
                .contains("correcao")
                .contains("anonimizacao, bloqueio ou eliminacao")
                .contains("portabilidade")
                .contains("compartilhamento")
                .contains("revogacao do consentimento")
                .contains("anpd")
                .contains("\"outro\"")
                .contains("legivel por maquina")
                .contains("15 dias");
    }

    @Test
    void thePolicyNamesTheOperatorsAndTheInternationalTransfer() {
        LegalText privacy = version("v4").privacy();
        String sharing =
                normalize(String.join(" ", section(privacy, "compartilhamento").paragraphs()));
        String transfer = normalize(String.join(
                " ",
                section(privacy, "local-de-armazenamento-e-transferencia-internacional")
                        .paragraphs()));

        assertThat(sharing)
                .contains("amazon web services (aws)")
                .contains("coingecko")
                .contains("jupiter")
                .contains("helius")
                .contains("quicknode");
        assertThat(transfer).contains("estados unidos").contains("us-east-1").contains("transferencia internacional");
    }

    @Test
    void thePolicyDescribesTheBrowserStorageAndTheFeedbackDeletion() {
        String privacy = all(version("v4").privacy());

        assertThat(privacy)
                .contains("mt_refresh")
                .contains("memetrade.theme")
                .contains("localstorage")
                .contains("memetrade.invite.acceptance")
                .contains("sessionstorage")
                .contains("na anonimizacao, os comentarios de feedback sao apagados na hora");
    }

    @Test
    void noFileOfV4SaysMemeTradeAnalyticsAndTheBrandIsMemeTrade() throws IOException {
        List<String> found = new ArrayList<>();
        for (String name : TEXT_FILES) {
            if (normalize(raw("v4/" + name)).contains("memetrade analytics")) {
                found.add(name);
            }
        }

        assertThat(found).isEmpty();
        assertThat(all(version("v4").terms())).contains("memetrade");
    }

    @Test
    void noFileOfV4PromisesProfitOrAsksForTheSecretPhrase() throws IOException {
        LegalVersion v4 = version("v4");
        assertThat(all(v4.terms()))
                .contains("nao ha promessa de lucro")
                .contains("nunca pedimos sua frase secreta nem sua chave privada");
        assertThat(all(v4.riskNotice())).contains("nao ha promessa de lucro");

        for (String name : TEXT_FILES) {
            assertThat(normalize(raw("v4/" + name)))
                    .as(name)
                    .doesNotContain("lucro garantido")
                    .doesNotContain("garantia de lucro")
                    .doesNotContain("detecta golpes")
                    .doesNotContain("informe sua frase secreta")
                    .doesNotContain("digite sua frase secreta")
                    .doesNotContain("envie sua chave privada");
        }
    }

    @Test
    void theSummariesHaveFiveToSevenTopicsAndTheRetentionTableEqualsTheOneOfV3() {
        LegalVersion v4 = version("v4");

        assertThat(v4.terms().summary()).hasSizeBetween(5, 7);
        assertThat(v4.privacy().summary()).hasSizeBetween(5, 7);
        assertThat(normalize(String.join(" ", v4.privacy().summary())))
                .contains("paper")
                .contains("cubo tecnologia");
        assertThat(v4.retention()).isEqualTo(version("v3").retention());
    }

    // ----- helpers -----

    private static List<LegalVersion> realVersions() {
        return LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), CATALOG).stream()
                .map(LoadedVersion::legal)
                .toList();
    }

    private static LegalVersion version(String name) {
        return realVersions().stream()
                .filter(item -> item.version().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("the real catalog has no " + name));
    }

    private static LegalSection section(LegalText text, String anchorPrefix) {
        return text.sections().stream()
                .filter(section -> section.id().startsWith(anchorPrefix))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no section with the anchor " + anchorPrefix));
    }

    private static String all(LegalText text) {
        List<String> all = new ArrayList<>(text.summary());
        for (LegalSection section : text.sections()) {
            all.add(section.title());
            all.addAll(section.paragraphs());
        }
        return normalize(String.join(" ", all));
    }

    private static String raw(String path) throws IOException {
        Resource resource = new PathMatchingResourcePatternResolver().getResource(CATALOG + path);
        assertThat(resource.exists()).as(path).isTrue();
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
}
