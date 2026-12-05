package com.memetrade.riskassessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.riskassessment.api.RiskBandLimits;
import com.memetrade.riskassessment.api.RiskBandLimits.RiskBandLimit;
import com.memetrade.riskassessment.api.RiskWeightsUnavailable;
import com.memetrade.testsupport.AbstractPostgresIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 4 of 261201-bot-delete-discovery U5 (BR1.4; NFR10.2; reliability-design.md RD-2): the ACTIVE weights and their
 * MEDIUM bound, read from the migrated table. The changes of the weights run inside a transaction that is rolled back,
 * so no other test of the shared database ever sees them.
 */
class RiskBandLimitsIT extends AbstractPostgresIT {

    @Autowired
    private RiskBandLimits limits;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private void rolledBack(Runnable body) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            body.run();
            status.setRollbackOnly();
        });
    }

    @Test
    void theActiveVersionAndItsMediumBoundAreRead() {
        RiskBandLimit expected = jdbc.sql("select version, medium_max from risk_weight_set where status = 'ACTIVE'")
                .query((rs, row) -> new RiskBandLimit(rs.getInt("version"), rs.getInt("medium_max")))
                .single();

        assertThat(limits.active()).isEqualTo(expected);
    }

    @Test
    void withoutAnActiveVersionTheWeightsAreUnavailable() {
        rolledBack(() -> {
            jdbc.sql("update risk_weight_set set status = 'RETIRED', retired_at = now() where status = 'ACTIVE'")
                    .update();

            assertThatThrownBy(() -> limits.active()).isInstanceOf(RiskWeightsUnavailable.class);
        });
        assertThat(limits.active().weightSetVersion()).isPositive();
    }

    @Test
    void anotherActivatedVersionIsReadAtOnceWithItsOwnBound() {
        rolledBack(() -> {
            int next = jdbc.sql("select coalesce(max(version), 0) + 1 from risk_weight_set")
                    .query(Integer.class)
                    .single();
            jdbc.sql("update risk_weight_set set status = 'RETIRED', retired_at = now() where status = 'ACTIVE'")
                    .update();
            jdbc.sql("""
                            insert into risk_weight_set (version, status, factors, low_max, medium_max, min_coverage,
                                created_at, created_by, activated_at)
                            select :next, 'ACTIVE', factors, 30, 55, min_coverage, now(), 'test', now()
                            from risk_weight_set where version = 1""").param("next", next).update();

            assertThat(limits.active()).isEqualTo(new RiskBandLimit(next, 55));
        });
    }
}
