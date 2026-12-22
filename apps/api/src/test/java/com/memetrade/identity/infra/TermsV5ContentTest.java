package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.RetentionItem;
import com.memetrade.identity.domain.legal.LegalSection;
import com.memetrade.identity.domain.legal.LegalText;
import com.memetrade.identity.domain.legal.LegalVersion;
import com.memetrade.identity.infra.LegalCatalogReader.LoadedVersion;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * 261221-site-comercial U2, Step 4, written BEFORE the texts of v5 (team.md Testing Posture: retention and the new
 * acceptance are personal-data logic; BR1.1 to BR1.7). With the REAL catalog of the classpath: v5 is v4 plus exactly
 * the passages of the document sent to the lawyer ({@code texto-para-o-advogado.md}), each in its section, and nothing
 * else changes. The passages are written here word for word: when the lawyer changes a sentence, it changes here first.
 */
@Tag("u2-legal-texts")
class TermsV5ContentTest {

    private static final String CATALOG = "classpath:terms/";
    private static final List<String> TEXT_FILES = List.of(
            "terms.txt", "risk-notice.txt", "privacy.txt", "terms-summary.txt", "privacy-summary.txt", "retention.tsv");

    private static final String DATA = "dados-que-tratamos-e-finalidade";
    private static final String LEGAL_BASIS = "base-legal";
    private static final String RETENTION = "retencao";
    private static final String SHARING = "compartilhamento";
    private static final String BROWSER = "armazenamento-no-navegador";

    /** The paragraphs that v5 adds, by section, in their order. */
    private static final Map<String, List<String>> ADDED = Map.of(
            DATA,
            List.of(
                    "E-mail informado no pedido de convite, no site, e o horário do pedido: só para mandar o convite do"
                            + " beta a quem pediu. Não usamos esse e-mail para publicidade.",
                    "Contagem de aberturas da página do site: guardamos só o total de cada dia, para saber quantas"
                            + " visitas viram pedidos. A contagem não usa cookie, não guarda o endereço IP e não"
                            + " identifica quem visitou.",
                    "Registros de acesso aos nossos servidores, com o endereço IP, o horário, o endereço chamado e a"
                            + " identificação do navegador: para proteger o serviço e investigar abuso ou invasão."),
            LEGAL_BASIS,
            List.of(
                    "Tratamos o e-mail do pedido de convite para atender ao pedido que você mesmo fez, antes de existir"
                            + " uma conta.",
                    "Tratamos os registros de acesso, inclusive os de quem não tem conta, por legítimo interesse na"
                            + " segurança do serviço."),
            RETENTION,
            List.of(
                    "O e-mail do pedido de convite é apagado 90 dias depois do pedido ou quando o convite é emitido, o"
                            + " que vier primeiro. Você pode pedir que ele seja apagado antes, pelo e-mail do"
                            + " encarregado de dados.",
                    "Depois de apagado da lista, o e-mail ainda pode ficar nas cópias de segurança do banco por até 30"
                            + " dias, até elas vencerem. Essas cópias servem só para recuperar o sistema depois de uma"
                            + " falha.",
                    "O convite é enviado à mão, pela caixa de e-mail do fundador do MemeTrade. A mensagem enviada, com o"
                            + " seu e-mail, fica nessa caixa e no provedor dela mesmo depois de o pedido ser apagado da"
                            + " lista. Você pode pedir que ela também seja apagada.",
                    "Para impedir abuso, o site limita quantas chamadas cada endereço IP pode fazer. Essa conferência"
                            + " usa o IP só na memória do servidor, por pouco tempo.",
                    "Os registros de acesso dos nossos servidores e da nossa rede guardam o endereço IP, o horário, o"
                            + " endereço chamado e a identificação do navegador de cada acesso aos nossos servidores,"
                            + " inclusive as chamadas feitas pelo site, por até 90 dias, só para a segurança do"
                            + " serviço. Não usamos esses registros para saber quem visitou o site nem para"
                            + " publicidade."),
            SHARING,
            List.of("Provedor da caixa de e-mail do fundador: envio do convite. Ele recebe e guarda a mensagem do"
                    + " convite, com o seu e-mail."));

    private static final String AWS_V4 =
            "Amazon Web Services (AWS): hospedagem da infraestrutura do MemeTrade, na região dos Estados Unidos"
                    + " (us-east-1). Todos os dados que esta política descreve ficam guardados nela.";
    private static final String AWS_V5 =
            "Amazon Web Services (AWS): hospedagem da infraestrutura do MemeTrade, na região dos Estados Unidos"
                    + " (us-east-1). Os dados que esta política descreve ficam guardados nela, menos a mensagem do"
                    + " convite.";
    private static final String THEME_V4 =
            "Escolha do tema, no localStorage (memetrade.theme): lembra se você escolheu o tema escuro. Fica só no seu"
                    + " aparelho, nunca é enviada aos nossos servidores e dura até você limpar os dados do navegador.";
    private static final String THEME_V5 =
            "Escolha do tema, no localStorage (memetrade.theme): lembra se você escolheu o tema escuro. O app e o site"
                    + " guardam, cada um, a própria escolha. Fica só no seu aparelho, nunca é enviada aos nossos"
                    + " servidores e dura até você limpar os dados do navegador.";

    /** The paragraphs of v4 that v5 rewrites: the new text, then the one it replaces. */
    private static final Map<String, String> SWAPPED = Map.of(AWS_V5, AWS_V4, THEME_V5, THEME_V4);

    private static final String SUMMARY_SUFFIX =
            " No site, guardamos o e-mail de quem pede convite por até 90 dias, só para mandar o convite.";

    @Test
    void everyNewPassageIsInItsSectionInTheOrderOfTheDocument() {
        LegalText privacy = version("v5").privacy();

        ADDED.forEach((id, passages) ->
                assertThat(section(privacy, id).paragraphs()).as(id).containsSubsequence(passages));
        assertThat(section(privacy, SHARING).paragraphs()).contains(AWS_V5).doesNotContain(AWS_V4);
        assertThat(section(privacy, BROWSER).paragraphs()).contains(THEME_V5).doesNotContain(THEME_V4);
    }

    /**
     * 261221-site-comercial U3, Step 11 (US6.1): the approved place, not only the approved section. Each block of new
     * paragraphs stands together, right after one paragraph of v4 and right before another one, or at the end.
     */
    @Test
    void everyNewPassageIsInItsApprovedPlaceInsideTheSection() {
        assertPlace(
                DATA,
                "Pedidos de titular e o e-mail informado",
                ADDED.get(DATA),
                "Registros de segurança e trilha de auditoria:");
        assertPlace(LEGAL_BASIS, "Tratamos os dados para executar o contrato", ADDED.get(LEGAL_BASIS), null);
        assertPlace(RETENTION, "Transações já registradas na rede Solana", ADDED.get(RETENTION), null);
        assertPlace(
                SHARING,
                "Helius e QuickNode:",
                ADDED.get(SHARING),
                "No REAL, as transações são enviadas à rede Solana");
        assertPlace(SHARING, "Usamos estes operadores", List.of(AWS_V5), "CoinGecko:");
        assertPlace(BROWSER, "Cookie mt_refresh:", List.of(THEME_V5), "Aceite do convite em andamento");
    }

    @Test
    void withoutTheNewPassagesThePolicyEqualsTheOneOfV4() {
        LegalText v5 = version("v5").privacy();

        List<LegalSection> restored = v5.sections().stream()
                .map(section -> new LegalSection(
                        section.id(),
                        section.title(),
                        section.paragraphs().stream()
                                .filter(paragraph -> !ADDED.getOrDefault(section.id(), List.of())
                                        .contains(paragraph))
                                .map(paragraph -> SWAPPED.getOrDefault(paragraph, paragraph))
                                .toList()))
                .toList();

        assertThat(restored).isEqualTo(version("v4").privacy().sections()).isNotEqualTo(v5.sections());
    }

    @Test
    void theTermsTheirSummaryAndTheRiskNoticeAreTheOnesOfV4ByteByByte() throws IOException {
        for (String name : List.of("terms.txt", "terms-summary.txt", "risk-notice.txt")) {
            assertThat(bytes("v5/" + name)).as(name).isEqualTo(bytes("v4/" + name));
        }
    }

    @Test
    void theSummaryOfThePolicyHasSevenItemsAndOnlyTheThirdOneGainsTheRequestForAnInvite() {
        List<String> v4 = version("v4").privacy().summary();
        List<String> expected = new ArrayList<>(v4);
        expected.set(2, v4.get(2) + SUMMARY_SUFFIX);

        assertThat(v4.get(2)).startsWith("Guardamos o endereço público da carteira");
        assertThat(version("v5").privacy().summary()).hasSize(7).isEqualTo(expected);
    }

    @Test
    void theRetentionTableIsTheOneOfV4PlusTheRequestForAnInvite() {
        List<RetentionItem> expected = new ArrayList<>(version("v4").retention());
        expected.add(new RetentionItem(
                "Pedido de convite feito no site (e-mail e horário)",
                "Mandar o convite do beta",
                "90 dias, ou até o convite ser emitido",
                "Apagar"));

        assertThat(version("v5").retention()).hasSize(23).isEqualTo(expected);
    }

    @Test
    void noFileKeepsTheMarksOfTheDocumentSentToTheLawyer() throws IOException {
        for (String name : TEXT_FILES) {
            assertThat(text("v5/" + name))
                    .as(name)
                    .doesNotContain("[confirmar]")
                    .doesNotContain("**")
                    .doesNotContain("\n>");
        }
    }

    /** BR1.3, BR1.5: the approved draft said both, and neither is what the system does. */
    @Test
    void noSentenceDeclaresALimitByEmailOrAnIpThatIsNeverWrittenToDisk() throws IOException {
        for (String name : List.of("privacy.txt", "privacy-summary.txt", "retention.tsv")) {
            assertThat(text("v5/" + name).toLowerCase(Locale.ROOT))
                    .as(name)
                    .doesNotContain("cada e-mail")
                    .doesNotContain("por e-mail pode")
                    .doesNotContain("código derivado")
                    .doesNotContain("em disco")
                    .doesNotContain("não guardamos o endereço ip")
                    .doesNotContain("não identificamos quem visitou");
        }
        List<String> limits = version("v5").privacy().sections().stream()
                .flatMap(section -> section.paragraphs().stream())
                .filter(paragraph -> paragraph.contains("limita"))
                .toList();
        assertThat(limits).containsExactly(ADDED.get(RETENTION).get(3));
    }

    // ----- helpers -----

    private static void assertPlace(String id, String before, List<String> passages, String after) {
        List<String> paragraphs = section(version("v5").privacy(), id).paragraphs();
        int first = paragraphs.indexOf(passages.get(0));
        assertThat(first).as("%s: the first new paragraph", id).isPositive();
        int end = first + passages.size();
        assertThat(paragraphs.subList(first, end)).as(id).isEqualTo(passages);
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

    private static String text(String path) throws IOException {
        return new String(bytes(path), StandardCharsets.UTF_8);
    }
}
