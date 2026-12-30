package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.RetentionItem;
import com.memetrade.identity.domain.legal.LegalSection;
import com.memetrade.identity.domain.legal.LegalText;
import com.memetrade.identity.domain.legal.LegalVersion;
import com.memetrade.identity.infra.LegalCatalogReader.LoadedVersion;
import com.memetrade.privacy.domain.RetentionCatalog;
import com.memetrade.privacy.domain.RetentionRule;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * 261229-cadastro-usuario U3, Step 3, written BEFORE the texts of v6 (NFR2.1 to NFR2.4, NFR2.6, NFR2.7; SD-1). With the
 * REAL catalog of the classpath: v6 is v5 plus exactly the passages of the document sent to the lawyer ({@code
 * rascunho-politica-v6.md}), each in its section, and nothing else changes. The passages are written here word for word:
 * when the lawyer changes a sentence, it changes here first.
 */
@Tag("u3-publication-readiness")
class TermsV6ContentTest {

    private static final String CATALOG = "classpath:terms/";
    private static final Path LAWYER_DRAFT = Path.of(
            "../../aidlc/spaces/default/intents/261229-cadastro-usuario/inception/delivery-planning/rascunho-politica-v6.md");
    private static final Path BACKUP_TF = Path.of("../../infra/terraform/modules/data/backup.tf");

    private static final String DATA = "dados-que-tratamos-e-finalidade";
    private static final String LEGAL_BASIS = "base-legal";
    private static final String RETENTION = "retencao";
    private static final String SHARING = "compartilhamento";
    private static final String RIGHTS = "seus-direitos-e-como-pedir";
    private static final String BROWSER = "armazenamento-no-navegador";
    private static final String MINORS = "menores-de-idade";

    /** NFR2.7: the two additions the first draft did not have; the document of the lawyer marks them as new. */
    private static final String REFUSED = "Se o seu cadastro for recusado, a sua conta e os seus bots deixam de comprar"
            + " até você enviar um cadastro válido. Você ainda pode parar os bots, encerrar posições e vender, pelas"
            + " regras dos termos de uso, e sacar para a sua carteira principal.";

    private static final List<String> BASIS = List.of(
            "Tratamos o nome, o e-mail e o país do cadastro, e o e-mail do convite, para executar o contrato de uso do"
                    + " beta e os passos que você pede antes dele.",
            "Tratamos a data de nascimento para executar o contrato, que só maiores de 18 anos podem aceitar.",
            "Tratamos o CPF, cifrado, e o código derivado dele por legítimo interesse em manter uma conta por pessoa e"
                    + " impedir abuso.",
            "Tratamos a situação da conta e o motivo escrito pelo administrador por legítimo interesse na segurança da"
                    + " plataforma.");

    /** The paragraphs that v6 adds, by section, in their order. */
    private static final Map<String, List<String>> ADDED = Map.of(
            DATA,
            List.of(
                    "Dados do cadastro: nome completo, e-mail, país onde você mora, data de nascimento e, para quem mora"
                            + " no Brasil, CPF. Usamos esses dados para saber quem usa a plataforma, impedir o uso por"
                            + " menores de 18 anos, manter uma conta por pessoa e falar com você sobre a sua conta. Não"
                            + " usamos esses dados para publicidade.",
                    "Do CPF, guardamos o número cifrado e um código derivado dele, que serve só para impedir que o mesmo"
                            + " CPF abra duas contas.",
                    "E-mail do convite: para que só a pessoa convidada use o convite.",
                    "Situação da conta: se o cadastro foi recusado, se a conta está bloqueada e o motivo que o"
                            + " administrador escreveu ao bloquear, desbloquear ou corrigir um dado.",
                    REFUSED),
            LEGAL_BASIS,
            BASIS,
            RETENTION,
            List.of("Depois de apagados, os dados do cadastro e o e-mail do convite ainda podem ficar nas cópias de"
                    + " segurança do banco por até 30 dias, até elas vencerem. Essas cópias servem só para recuperar o"
                    + " sistema depois de uma falha."),
            SHARING,
            List.of("Os dados do cadastro são vistos só por você e pelos administradores do MemeTrade. O CPF aparece"
                    + " sempre com parte dos números escondida, inclusive para os administradores. Nenhum dado do"
                    + " cadastro é enviado à Jupiter, à Helius nem à QuickNode."),
            RIGHTS,
            List.of(
                    "Na Conta, você vê os dados do cadastro e muda nome, e-mail e país. Para corrigir o CPF ou a data de"
                            + " nascimento, escreva para administrativo@cubotecnologia.com.br. Os dados do cadastro entram na"
                            + " cópia que você pode pedir, com o CPF parcialmente escondido, e são apagados quando você exclui a"
                            + " conta."),
            BROWSER,
            List.of("O que você digita no cadastro não fica guardado no navegador. Se você recarregar a página, precisa"
                    + " preencher de novo."),
            MINORS,
            List.of("Conferimos a data de nascimento no cadastro. Quem tem menos de 18 anos não pode criar conta, e os"
                    + " dados digitados não são guardados. Se a pessoa já tem conta, guardamos só que o cadastro foi"
                    + " recusado e o motivo."));

    private static final String SUMMARY_SUFFIX =
            " Guardamos nome, e-mail, país, data de nascimento e, para quem mora no Brasil, CPF, enquanto a sua conta"
                    + " existir. O CPF fica cifrado.";

    /** NFR2.4: the files of v5 as they are in force since 2026-12-22. */
    private static final Map<String, String> V5_SHA256 = Map.of(
            "terms.txt",
            "0e8e556d6dfdd87625f7123d868cfa4137b099150fc3a8f683ecee15ccf94129",
            "terms-summary.txt",
            "f2d72c096023c64b448ff30dfed839d96f6888a2f0a6470fde62c71fc6ca12a2",
            "risk-notice.txt",
            "61db01f9155a45cf7c174b7899f07b66065d5fb3f157425f98579f1f07bcf012",
            "privacy.txt",
            "ae3fff85cfb878f24504fe86f19dbf7a6f2e0de4f3f3c61740b2ef9e2847f69e",
            "privacy-summary.txt",
            "b53705b2bc26783a0c2fbb2e235bdf13f15b8f904a30c4e206e6492e05235660",
            "retention.tsv",
            "dcb1c9d5829dbbec56cb32c4e97993f4abb0ac97ee807d88a90db1984c554c94");

    @Test
    void everyNewPassageIsInItsPlaceInsideItsSection() {
        assertPlace(DATA, "Convite usado:", "Bots, limites e histórico de operações simuladas");
        assertPlace(LEGAL_BASIS, "Tratamos os registros de acesso", null);
        assertPlace(RETENTION, "Os registros de acesso dos nossos servidores", null);
        assertPlace(SHARING, "Provedor da caixa de e-mail do fundador:", "No REAL, as transações são enviadas");
        assertPlace(RIGHTS, "Com login, faça o pedido na sua Conta", "Se você não consegue entrar");
        assertPlace(BROWSER, "Aceite do convite em andamento", null);
        assertPlace(MINORS, "O MemeTrade é só para maiores de 18 anos.", null);
    }

    @Test
    void withoutTheNewPassagesThePolicyEqualsTheOneOfV5() {
        LegalText v6 = version("v6").privacy();

        List<LegalSection> restored = v6.sections().stream()
                .map(section -> new LegalSection(
                        section.id(),
                        section.title(),
                        section.paragraphs().stream()
                                .filter(paragraph -> !ADDED.getOrDefault(section.id(), List.of())
                                        .contains(paragraph))
                                .toList()))
                .toList();

        assertThat(restored).isEqualTo(version("v5").privacy().sections()).isNotEqualTo(v6.sections());
    }

    @Test
    void theTermsTheirSummaryAndTheRiskNoticeAreTheOnesOfV5ByteByByte() throws IOException {
        for (String name : List.of("terms.txt", "terms-summary.txt", "risk-notice.txt")) {
            assertThat(bytes("v6/" + name)).as(name).isEqualTo(bytes("v5/" + name));
        }
    }

    @Test
    void noFileOfV5ChangedInAByte() throws Exception {
        for (Map.Entry<String, String> file : V5_SHA256.entrySet()) {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes("v5/" + file.getKey()));
            assertThat(HexFormat.of().formatHex(digest)).as(file.getKey()).isEqualTo(file.getValue());
        }
    }

    @Test
    void theSummaryOfThePolicyHasSevenItemsAndOnlyTheThirdOneGainsTheRegistration() {
        List<String> v5 = version("v5").privacy().summary();
        List<String> expected = new ArrayList<>(v5);
        expected.set(2, v5.get(2) + SUMMARY_SUFFIX);

        assertThat(v5.get(2)).startsWith("Guardamos o endereço público da carteira");
        assertThat(version("v6").privacy().summary()).hasSize(7).isEqualTo(expected);
    }

    /** NFR2.2: v6 has no mark, so RetentionConformanceTest only asks it to be a start of the catalog; this asks all. */
    @Test
    void theTwentyEightRowsOfTheTableAreTheOnesOfTheCatalogOneByOne() {
        List<RetentionItem> table = version("v6").retention();
        List<RetentionRule> rules = RetentionCatalog.rulesOf("v6");

        assertThat(table).hasSize(28);
        assertThat(rules).hasSize(28);
        for (int row = 0; row < 28; row++) {
            assertThat(table.get(row))
                    .as("row %d (%s)", row + 1, rules.get(row).id())
                    .isEqualTo(rules.get(row).toItem());
        }
        assertThat(table.subList(0, 23)).isEqualTo(version("v5").retention());
    }

    /** NFR2.7: what the first draft did not say is in the document of the lawyer, each passage marked as new. */
    @Test
    void theAdditionsAndEveryOtherPassageAreInTheDocumentOfTheLawyer() throws IOException {
        String draft = Files.readString(LAWYER_DRAFT, StandardCharsets.UTF_8);

        List<String> additions = new ArrayList<>(BASIS);
        additions.add(REFUSED);
        for (String addition : additions) {
            assertThat(draft).contains("> **[novo]** " + addition + "\n");
        }
        assertThat(Pattern.compile("\\*\\*\\[novo]\\*\\*").matcher(draft).results())
                .as("only the additions are marked as new")
                .hasSize(additions.size());
        ADDED.values().stream()
                .flatMap(List::stream)
                .filter(passage -> !additions.contains(passage))
                .forEach(passage -> assertThat(draft).contains("> " + passage + "\n"));
        assertThat(draft).contains("> " + SUMMARY_SUFFIX.strip() + "\n");
    }

    /** NFR2.3: the text promises the period the daily copies really have on AWS. */
    @Test
    void thePeriodOfTheBackupCopiesIsTheOneOfTheTerraform() throws IOException {
        Matcher days = Pattern.compile(
                        "variable \"daily_backup_retention_days\" \\{[^}]*?\\bdefault\\s*=\\s*(\\d+)", Pattern.DOTALL)
                .matcher(Files.readString(BACKUP_TF, StandardCharsets.UTF_8));

        assertThat(days.find()).as("the variable of backup.tf").isTrue();
        assertThat(ADDED.get(RETENTION).getFirst()).contains("por até " + days.group(1) + " dias");
        assertThat(section(version("v6").privacy(), RETENTION).paragraphs())
                .contains(ADDED.get(RETENTION).getFirst());
    }

    /** NFR2.6: no mark of the draft and nothing of a person: no CPF number and no e-mail but the published contact. */
    @Test
    void noFileKeepsAMarkOfTheDraftNorADatumOfAPerson() throws IOException {
        for (String name : List.of("privacy.txt", "privacy-summary.txt", "retention.tsv", "version.properties")) {
            String text = new String(bytes("v6/" + name), StandardCharsets.UTF_8);
            assertThat(text)
                    .as(name)
                    .doesNotContainIgnoringCase("[novo]")
                    .doesNotContainIgnoringCase("a decidir")
                    .doesNotContainIgnoringCase("rascunho")
                    .doesNotContain("[confirmar]")
                    .doesNotContain("**")
                    .doesNotContain("\n>")
                    .doesNotContainPattern("\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}(?!\\d)");
            assertThat(Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+")
                            .matcher(text)
                            .results()
                            .map(match -> match.group()))
                    .as(name)
                    .allMatch("administrativo@cubotecnologia.com.br"::equals);
        }
    }

    // ----- helpers -----

    private static void assertPlace(String id, String before, String after) {
        List<String> passages = ADDED.get(id);
        List<String> paragraphs = section(version("v6").privacy(), id).paragraphs();
        int first = paragraphs.indexOf(passages.getFirst());
        assertThat(first).as("%s: the first new paragraph", id).isPositive();
        int end = first + passages.size();
        assertThat(paragraphs.subList(first, Math.min(end, paragraphs.size())))
                .as(id)
                .isEqualTo(passages);
        assertThat(paragraphs.get(first - 1)).as("%s: the paragraph before", id).startsWith(before);
        if (after == null) {
            assertThat(paragraphs)
                    .as("%s: nothing after the new paragraphs", id)
                    .hasSize(end);
        } else {
            assertThat(paragraphs.get(end)).as("%s: the paragraph after", id).startsWith(after);
        }
    }

    private static LegalVersion version(String name) {
        return LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), CATALOG).stream()
                .map(LoadedVersion::legal)
                .filter(item -> item.version().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("the real catalog has no " + name));
    }

    private static LegalSection section(LegalText text, String id) {
        return text.sections().stream()
                .filter(section -> section.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no section with the anchor " + id));
    }

    private static byte[] bytes(String path) throws IOException {
        Resource resource = new PathMatchingResourcePatternResolver().getResource(CATALOG + path);
        assertThat(resource.exists()).as(path).isTrue();
        try (InputStream in = resource.getInputStream()) {
            return in.readAllBytes();
        }
    }
}
