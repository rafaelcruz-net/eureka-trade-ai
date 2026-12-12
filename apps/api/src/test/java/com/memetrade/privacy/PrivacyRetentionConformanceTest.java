package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.privacy.domain.Enforcer;
import com.memetrade.privacy.domain.PendingRetention;
import com.memetrade.privacy.domain.RetentionCatalog;
import com.memetrade.privacy.domain.RetentionConformance;
import com.memetrade.privacy.domain.RetentionConformance.Divergence;
import com.memetrade.privacy.domain.RetentionRule;
import com.memetrade.shared.retention.RetentionAnchor;
import com.memetrade.shared.retention.RetentionEnforcerDeclaration;
import com.memetrade.shared.retention.RetentionTerm;
import com.memetrade.testsupport.RetentionDeclarations;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U1, Step 15: WRITTEN BEFORE THE CODE (BR4.3; ADR-004; NFR13.3; US4.4). The snapshots of the P&L
 * PAPER enter the row PAPER_HISTORY of the retention catalog with their purge of 31 days: the row stays GUARD ("while
 * the account exists") with the same text of the policy, and the conformance accepts, inside that GUARD row, a purge
 * with a shorter period than the account, checked against the declaration (J7) of the purge like any PURGE row.
 */
@Tag("u1-pnl-chart")
class PrivacyRetentionConformanceTest {

    private static final String PURGE = "pnlSnapshotPurge";

    @Test
    void thePaperHistoryRowStaysAGuardWithTheSameTextAndDeclaresThePurgeOf31DaysOfTheSnapshots() {
        RetentionRule paperHistory = row("PAPER_HISTORY");

        assertThat(paperHistory.enforcer().kind()).isEqualTo(Enforcer.Kind.GUARD);
        assertThat(paperHistory.period().label()).isEqualTo("Enquanto a conta existir");
        assertThat(paperHistory.dataItem()).isEqualTo("Bots e histórico de operações PAPER");
        assertThat(paperHistory.endAction()).isEqualTo("Manter sem vínculo com você depois da anonimização");
        assertThat(paperHistory.enforcer().guardedPurges())
                .containsExactly(new Enforcer.GuardedPurge(PURGE, RetentionTerm.days(31), RetentionAnchor.CREATED));
    }

    @Test
    void theCatalogConformsWithTheDeclarationOfThePurgeOfTheSnapshots() {
        List<RetentionEnforcerDeclaration> declarations = RetentionDeclarations.fromApplicationYml();

        assertThat(declarations).anySatisfy(declaration -> {
            assertThat(declaration.purgeId()).isEqualTo(PURGE);
            assertThat(declaration.retention()).isEqualTo(RetentionTerm.days(31));
            assertThat(declaration.anchor()).isEqualTo(RetentionAnchor.CREATED);
        });
        assertThat(RetentionConformance.check(RetentionCatalog.rules(), declarations, PendingRetention.entries()))
                .isEmpty();
    }

    @Test
    void anotherPeriodOfThePurgeInsideTheGuardIsADivergenceNamingTheRowAndBothPeriods() {
        List<RetentionEnforcerDeclaration> declarations = replace(
                RetentionDeclarations.fromApplicationYml(),
                RetentionEnforcerDeclaration.of(PURGE, RetentionTerm.days(45), RetentionAnchor.CREATED));

        List<Divergence> divergences =
                RetentionConformance.check(RetentionCatalog.rules(), declarations, PendingRetention.entries());

        assertThat(divergences).hasSize(1);
        assertThat(divergences.getFirst().ruleId()).isEqualTo("PAPER_HISTORY");
        assertThat(divergences.getFirst().declared()).isEqualTo("31 days from CREATED (" + PURGE + ")");
        assertThat(divergences.getFirst().applied()).isEqualTo("45 days from CREATED (" + PURGE + ")");
    }

    @Test
    void aMissingDeclarationOfThePurgeInsideTheGuardIsADivergence() {
        List<RetentionEnforcerDeclaration> declarations = new ArrayList<>(RetentionDeclarations.fromApplicationYml());
        declarations.removeIf(declaration -> declaration.purgeId().equals(PURGE));

        List<Divergence> divergences =
                RetentionConformance.check(RetentionCatalog.rules(), declarations, PendingRetention.entries());

        assertThat(divergences).singleElement().satisfies(divergence -> {
            assertThat(divergence.ruleId()).isEqualTo("PAPER_HISTORY");
            assertThat(divergence.applied()).contains("no declaration of the purge " + PURGE);
        });
    }

    private static RetentionRule row(String id) {
        return RetentionCatalog.rules().stream()
                .filter(rule -> rule.id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    private static List<RetentionEnforcerDeclaration> replace(
            List<RetentionEnforcerDeclaration> declarations, RetentionEnforcerDeclaration replacement) {
        List<RetentionEnforcerDeclaration> replaced = new ArrayList<>();
        for (RetentionEnforcerDeclaration declaration : declarations) {
            replaced.add(declaration.purgeId().equals(replacement.purgeId()) ? replacement : declaration);
        }
        return replaced;
    }
}
