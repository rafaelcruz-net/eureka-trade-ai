package com.memetrade.privacy.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.RetentionItem;
import com.memetrade.shared.retention.RetentionAnchor;
import com.memetrade.shared.retention.RetentionTerm;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Passo 8 of u2-retention (US1.4, BR2.9; tests written after this layer): the retention catalog of the Privacy module
 * holds the rows of the policy (13 of v2, 22 of v3 since 261113-trading-real-bot U6) in its order, each with who applies it, and refuses an inconsistent row.
 */
@Tag("u2-retention")
class RetentionCatalogTest {

    @Test
    void theCatalogHasExactlyTheTwentyEightRowsOfThePolicyInTheirOrder() {
        List<RetentionRule> rules = RetentionCatalog.rules();

        assertThat(rules).hasSize(28);
        assertThat(rules)
                .extracting(RetentionRule::id)
                .containsExactly(
                        "ACCOUNT",
                        "PAPER_HISTORY",
                        "TERMS_ACCEPTANCES",
                        "AUDIT_TRAIL",
                        "AUDIT_OUTBOX",
                        "FEEDBACK",
                        "HOLD_NO_TRADE_DECISIONS",
                        "APPROVED_RISK_EVALUATIONS",
                        "IDEMPOTENCY_KEYS",
                        "LOGIN_CHALLENGES",
                        "SESSIONS",
                        "DATA_SUBJECT_REQUESTS",
                        // 261113-trading-real-bot U3, loop-back 1 of Build and Test (U3-NFR3.7).
                        "REAL_RISK_EVALUATIONS",
                        // 261113-trading-real-bot U6, Step 19 (review-03 R-12): the data of the REAL in the policy v3.
                        "REAL_BOT_WALLET",
                        "REAL_LEDGER",
                        "REAL_ORDERS",
                        "REAL_DECISION_REQUESTS",
                        "REAL_CONDITIONAL_EXITS",
                        "REAL_RELEASES",
                        "REAL_RECONCILIATIONS",
                        "REAL_DIVERGENCES",
                        "REAL_TXSIGNER_COMMANDS",
                        // 261221-site-comercial: in the purges since U1, in the texts from v5 on (U2, BR3.1).
                        "WAITLIST_REQUEST",
                        // 261229-cadastro-usuario U3 (NFR2.2, SD-2): in the texts from v6 on.
                        "USER_REGISTRATION",
                        "INVITE_EMAIL",
                        "REGISTRATION_REFUSAL",
                        "ACCOUNT_BLOCK",
                        "ADMIN_ACTION_REASON");
        assertThat(rules)
                .extracting(RetentionRule::order)
                .containsExactlyElementsOf(IntStream.rangeClosed(1, 28).boxed().toList());
    }

    /** 261229-cadastro-usuario U3 (NFR2.2, SD-2), written before the rows: v4 and v5 keep theirs, v6 has five more. */
    @Test
    void v4KeepsTwentyTwoRowsV5TwentyThreeAndFromV6OnThereAreTwentyEight() {
        List<RetentionRule> rules = RetentionCatalog.rules();

        assertThat(RetentionCatalog.rulesOf("v4")).hasSize(22).isEqualTo(rules.subList(0, 22));
        assertThat(RetentionCatalog.rulesOf("v5")).hasSize(23).isEqualTo(rules.subList(0, 23));
        for (String version : List.of("v6", "v7", "v10")) {
            assertThat(RetentionCatalog.rulesOf(version))
                    .as(version)
                    .hasSize(28)
                    .isEqualTo(rules);
        }
        assertThat(rules.subList(23, 28))
                .allMatch(rule -> rule.sinceTermsVersion().equals(SinceTermsVersion.named("v6")));
    }

    /** 261229-cadastro-usuario U3 (NFR2.2): the words of the draft sent to the lawyer, field by field. */
    @Test
    void theFiveRowsOfTheRegistrationSayWhatTheDraftOfThePolicySays() {
        assertThat(RetentionCatalog.rulesOf("v6").stream().skip(23).map(RetentionRule::toItem))
                .containsExactly(
                        new RetentionItem(
                                "Cadastro (nome, e-mail, país, data de nascimento e CPF)",
                                "Saber quem usa a plataforma, idade mínima e uma conta por pessoa",
                                "Enquanto a conta existir",
                                "Apagar"),
                        new RetentionItem(
                                "E-mail do convite",
                                "Só a pessoa convidada usar o convite",
                                "Até o convite ser usado, cancelado ou vencer; no vencimento, em até 24 horas",
                                "Apagar"),
                        new RetentionItem(
                                "Cadastro recusado",
                                "Pedir um cadastro válido",
                                "Até o cadastro ser aceito ou a conta ser excluída",
                                "Apagar"),
                        new RetentionItem(
                                "Bloqueio da conta e motivo",
                                "Segurança da plataforma",
                                "Até o desbloqueio ou a exclusão da conta",
                                "Apagar"),
                        new RetentionItem(
                                "Motivo de correção e de desbloqueio",
                                "Saber por que um dado ou a situação da conta mudou",
                                "Enquanto a conta existir",
                                "Apagar"));
    }

    /** 261229-cadastro-usuario U3 (NFR2.2): the purge of the e-mail is the one U2 built and declares. */
    @Test
    void theEmailOfTheInviteUsesThePurgeThatAlreadyExists() {
        RetentionRule email = RetentionCatalog.find("INVITE_EMAIL").orElseThrow();

        assertThat(email.period().term()).contains(RetentionTerm.hours(24));
        assertThat(email.period().anchor()).contains(RetentionAnchor.EXPIRED);
        assertThat(email.enforcer().purgeId()).contains("invite-email-purge");
    }

    /** 261221-site-comercial U2 (BR3.4): the policy names every row, so no row waits for the next version any more. */
    @Test
    void noRowWaitsForTheNextVersionOfTheTexts() {
        List<String> waiting = RetentionCatalog.rules().stream()
                .filter(rule -> rule.sinceTermsVersion().kind() == SinceTermsVersion.Kind.NEXT_VERSION)
                .map(RetentionRule::id)
                .toList();

        assertThat(waiting).isEmpty();
    }

    /** 261221-site-comercial U2 (BR3.1): the versions before v5 keep the 22 rows they had. */
    @Test
    void theVersionsBeforeV5HaveTheTwentyTwoRowsWithoutTheRequestForAnInvite() {
        List<RetentionRule> beforeTheRequest = RetentionCatalog.rules().subList(0, 22);

        for (String version : List.of("v2", "v3", "v4")) {
            assertThat(RetentionCatalog.rulesOf(version)).as(version).isEqualTo(beforeTheRequest);
        }
        assertThat(beforeTheRequest).allMatch(rule -> rule.sinceTermsVersion().equals(SinceTermsVersion.always()));
    }

    /**
     * 261221-site-comercial U2 (BR3.1): the request for an invite is the row 23 from v5 on. 261229-cadastro-usuario U3:
     * it is the last one of v5 only, since v6 adds the rows of the registration after it.
     */
    @Test
    void fromV5OnTheTableHasTheRequestForAnInviteAndItIsTheLastOfTheTwentyThreeRowsOfV5() {
        for (String version : List.of("v5", "v6", "v10")) {
            assertThat(RetentionCatalog.rulesOf(version).subList(0, 23))
                    .as(version)
                    .isEqualTo(RetentionCatalog.rules().subList(0, 23));
        }
        assertThat(RetentionCatalog.rulesOf("v5"))
                .hasSize(23)
                .last()
                .extracting(RetentionRule::id)
                .isEqualTo("WAITLIST_REQUEST");
        assertThat(RetentionCatalog.find("WAITLIST_REQUEST").orElseThrow().sinceTermsVersion())
                .isEqualTo(SinceTermsVersion.named("v5"));
    }

    /** 261221-site-comercial U1 (BR3.4, C9). */
    @Test
    void theRequestForAnInviteStaysNinetyDaysOrUntilTheInvite() {
        RetentionRule request = RetentionCatalog.find("WAITLIST_REQUEST").orElseThrow();

        assertThat(request.toItem())
                .isEqualTo(new RetentionItem(
                        "Pedido de convite feito no site (e-mail e horário)",
                        "Mandar o convite do beta",
                        "90 dias, ou até o convite ser emitido",
                        "Apagar"));
        assertThat(request.period().term()).contains(RetentionTerm.days(90));
        assertThat(request.period().anchor()).contains(RetentionAnchor.CREATED);
        assertThat(request.enforcer().purgeId()).contains("waitlist-request-purge");
    }

    @Test
    void aNamedVersionHoldsFromItselfOn() {
        SinceTermsVersion fromFive = SinceTermsVersion.named("v5");

        assertThat(fromFive.covers("v4")).isFalse();
        assertThat(fromFive.covers("v5")).isTrue();
        assertThat(fromFive.covers("v10")).isTrue();
        assertThat(SinceTermsVersion.always().covers("v1")).isTrue();
        assertThat(SinceTermsVersion.nextVersion().covers("v99")).isFalse();
        assertThatThrownBy(() -> SinceTermsVersion.named("5")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () -> new SinceTermsVersion(SinceTermsVersion.Kind.NAMED_VERSION, java.util.Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theRowsWhileTheAccountExistsAreGuardsAndEveryOtherRowHasItsPurge() {
        List<RetentionRule> rules = RetentionCatalog.rules();

        assertThat(rules.stream().filter(rule -> rule.enforcer().kind() == Enforcer.Kind.GUARD))
                .extracting(RetentionRule::id)
                .containsExactly(
                        "ACCOUNT",
                        "PAPER_HISTORY",
                        "TERMS_ACCEPTANCES",
                        "REAL_BOT_WALLET",
                        "REAL_LEDGER",
                        // 261229-cadastro-usuario U3: all of them go with the account (the draft of the policy).
                        "USER_REGISTRATION",
                        "REGISTRATION_REFUSAL",
                        "ACCOUNT_BLOCK",
                        "ADMIN_ACTION_REASON");
        // u4-data-requests (BR4.15): the data subject requests are no longer PLANNED; their purge exists.
        assertThat(rules.stream().filter(rule -> rule.enforcer().kind() == Enforcer.Kind.PLANNED))
                .isEmpty();
        assertThat(rules.stream().filter(rule -> rule.enforcer().kind() == Enforcer.Kind.PURGE))
                .extracting(rule -> rule.enforcer().purgeId().orElseThrow())
                .containsExactly(
                        "auditRetention",
                        "auditOutboxCleanup",
                        "feedbackPurge",
                        "decisionPurge",
                        "riskcontrol-purge",
                        "idempotencyCleanup",
                        "loginChallengePurge",
                        "sessionPurge",
                        "dataSubjectRequestPurge",
                        "real-risk-purge",
                        "real-execution-purge/orders",
                        "real-execution-purge/decisions",
                        "real-exits-purge",
                        "real-ops-purge/releases",
                        "real-ops-purge/reconciliations",
                        "real-ops-purge/divergences",
                        "real-ops-purge/txsigner-commands",
                        "waitlist-request-purge",
                        "invite-email-purge");
    }

    /**
     * 261113-trading-real-bot U6, Step 19 (review-03 R-12), written before the rows: the data of the REAL that the policy
     * v3 lists has its own row, with the period the code applies. The bot wallet and the ledger are never purged: they
     * stay while the account exists (the ledger is append-only, deposits too) and the anonymization closes the wallet
     * and clears its addresses and consents. Orders, conditional exits, releases and divergences go 5 years after their
     * anchor (the triggers of 0019, 0021 and 0022); decision requests, reconciliations and commands to the TxSigner go
     * after 13 months.
     */
    @Test
    void theRealRowsStateWhatTheCodeKeepsAndWhatItsPurgesDelete() {
        assertGuard("REAL_BOT_WALLET", "Carteira do bot", "Anonimizar");
        assertGuard("REAL_LEDGER", "Ledger", "nunca é apagado nem editado");
        assertPurge("REAL_ORDERS", RetentionTerm.months(60), RetentionAnchor.CREATED, "real-execution-purge/orders");
        assertPurge(
                "REAL_DECISION_REQUESTS",
                RetentionTerm.months(13),
                RetentionAnchor.CONCLUDED,
                "real-execution-purge/decisions");
        assertPurge("REAL_CONDITIONAL_EXITS", RetentionTerm.months(60), RetentionAnchor.ENDED, "real-exits-purge");
        assertPurge("REAL_RELEASES", RetentionTerm.months(60), RetentionAnchor.ENDED, "real-ops-purge/releases");
        assertPurge(
                "REAL_RECONCILIATIONS",
                RetentionTerm.months(13),
                RetentionAnchor.CREATED,
                "real-ops-purge/reconciliations");
        assertPurge(
                "REAL_DIVERGENCES", RetentionTerm.months(60), RetentionAnchor.CONCLUDED, "real-ops-purge/divergences");
        assertPurge(
                "REAL_TXSIGNER_COMMANDS",
                RetentionTerm.months(13),
                RetentionAnchor.CONCLUDED,
                "real-ops-purge/txsigner-commands");
        assertThat(RetentionCatalog.find("REAL_ORDERS").orElseThrow().toItem().period())
                .isEqualTo("5 anos");
        assertThat(RetentionCatalog.find("REAL_CONDITIONAL_EXITS")
                        .orElseThrow()
                        .toItem()
                        .period())
                .isEqualTo("5 anos após o fim");
    }

    private static void assertGuard(String id, String dataItemPart, String endActionPart) {
        RetentionRule rule = RetentionCatalog.find(id).orElseThrow();
        assertThat(rule.enforcer().kind()).as(id).isEqualTo(Enforcer.Kind.GUARD);
        assertThat(rule.period().kind()).as(id).isEqualTo(RetentionPeriod.Kind.WHILE_ACCOUNT_EXISTS);
        assertThat(rule.dataItem()).as(id).contains(dataItemPart);
        assertThat(rule.endAction()).as(id).contains(endActionPart);
    }

    private static void assertPurge(String id, RetentionTerm term, RetentionAnchor anchor, String purgeId) {
        RetentionRule rule = RetentionCatalog.find(id).orElseThrow();
        assertThat(rule.enforcer().purgeId()).as(id).contains(purgeId);
        assertThat(rule.period().term()).as(id).contains(term);
        assertThat(rule.period().anchor()).as(id).contains(anchor);
        assertThat(rule.endAction()).as(id).isEqualTo("Apagar");
        assertThat(rule.dataItem()).as(id).contains("REAL");
    }

    /**
     * 261113-trading-real-bot U3, loop-back 1 of Build and Test (U3-NFR3.7, tests written before the row): the evaluations,
     * the closed reservations and the daily photos of the REAL barrier stay 13 months from when they are written and are
     * then deleted by the daily purge of the REAL barrier ({@code real-risk-purge}), the same end the purge applies.
     */
    @Test
    void theRealBarrierEvaluationsStayThirteenMonthsAndAreDeletedByTheRealPurge() {
        RetentionRule real = RetentionCatalog.find("REAL_RISK_EVALUATIONS").orElseThrow();

        assertThat(real.period().kind()).isEqualTo(RetentionPeriod.Kind.FIXED);
        assertThat(real.period().term()).contains(RetentionTerm.months(13));
        assertThat(real.period().anchor()).contains(RetentionAnchor.CREATED);
        assertThat(real.period().describe()).isEqualTo("13 months from CREATED");
        assertThat(real.enforcer().kind()).isEqualTo(Enforcer.Kind.PURGE);
        assertThat(real.enforcer().purgeId()).contains("real-risk-purge");
        assertThat(real.endAction()).isEqualTo("Apagar");
        assertThat(real.toItem().period()).isEqualTo("13 meses");
    }

    @Test
    void theRealRowIsNotThePaperRowAndKeepsItsOwnPeriod() {
        RetentionRule paper = RetentionCatalog.find("APPROVED_RISK_EVALUATIONS").orElseThrow();
        RetentionRule real = RetentionCatalog.find("REAL_RISK_EVALUATIONS").orElseThrow();

        assertThat(real.dataItem()).isNotEqualTo(paper.dataItem()).contains("REAL");
        assertThat(real.enforcer().purgeId()).isNotEqualTo(paper.enforcer().purgeId());
        assertThat(paper.period().term()).contains(RetentionTerm.days(30));
    }

    @Test
    void theDataSubjectRequestsLeaveTwelveMonthsAfterTheirConclusion() {
        RetentionRule requests = RetentionCatalog.find("DATA_SUBJECT_REQUESTS").orElseThrow();

        assertThat(requests.period().term()).contains(RetentionTerm.months(12));
        assertThat(requests.period().anchor()).contains(RetentionAnchor.CONCLUDED);
        assertThat(requests.enforcer().purgeId()).contains("dataSubjectRequestPurge");
    }

    @Test
    void theNewPurgesOfThisUnitStateTheirPeriodsAndAnchors() {
        RetentionRule challenges = RetentionCatalog.find("LOGIN_CHALLENGES").orElseThrow();
        RetentionRule sessions = RetentionCatalog.find("SESSIONS").orElseThrow();

        assertThat(challenges.period().term()).contains(RetentionTerm.hours(24));
        assertThat(challenges.period().anchor()).contains(RetentionAnchor.EXPIRED);
        assertThat(sessions.period().term()).contains(RetentionTerm.days(30));
        assertThat(sessions.period().anchor()).contains(RetentionAnchor.ENDED);
        assertThat(sessions.period().describe()).isEqualTo("30 days from ENDED");
        assertThat(RetentionCatalog.find("ACCOUNT").orElseThrow().period().describe())
                .isEqualTo("while the account exists");
        assertThat(RetentionCatalog.find("UNKNOWN")).isEmpty();
    }

    @Test
    void aRowBecomesTheItemOfThePolicyTableWithTheLabelAsPeriod() {
        RetentionItem item =
                RetentionCatalog.find("LOGIN_CHALLENGES").orElseThrow().toItem();

        assertThat(item)
                .isEqualTo(new RetentionItem(
                        "Desafios de login", "Verificar a assinatura de entrada", "24 horas após expirar", "Apagar"));
    }

    @Test
    void thePendingListIsEmptySinceU4DeliveredTheDataSubjectRequestPurge() {
        assertThat(PendingRetention.entries()).isEmpty();
        assertThat(PendingRetention.find("DATA_SUBJECT_REQUESTS")).isEmpty();
        assertThat(PendingRetention.find("SESSIONS")).isEmpty();
    }

    @Test
    void aGuardWithAFixedPeriodIsRefused() {
        assertThatThrownBy(() -> new RetentionRule(
                        "BAD_GUARD",
                        1,
                        "Dado",
                        "Finalidade",
                        RetentionPeriod.fixed(RetentionTerm.days(1), RetentionAnchor.CREATED, "1 dia"),
                        "Apagar",
                        Enforcer.guard()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BAD_GUARD");
    }

    @Test
    void inconsistentPeriodsEnforcersAndRowsAreRefused() {
        assertThatThrownBy(() -> new RetentionPeriod(
                        RetentionPeriod.Kind.FIXED,
                        java.util.Optional.empty(),
                        java.util.Optional.of(RetentionAnchor.CREATED),
                        "x"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RetentionPeriod.whileAccountExists(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () -> new Enforcer(Enforcer.Kind.PURGE, java.util.Optional.empty(), java.util.Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetentionRule(
                        "lower_case",
                        1,
                        "Dado",
                        "Finalidade",
                        RetentionPeriod.whileAccountExists("x"),
                        "Apagar",
                        Enforcer.guard()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetentionRule(
                        "NO_ORDER",
                        0,
                        "Dado",
                        "Finalidade",
                        RetentionPeriod.whileAccountExists("x"),
                        "Apagar",
                        Enforcer.guard()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetentionRule(
                        "NO_TEXT",
                        1,
                        " ",
                        "Finalidade",
                        RetentionPeriod.whileAccountExists("x"),
                        "Apagar",
                        Enforcer.guard()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dataItem");
    }
}
