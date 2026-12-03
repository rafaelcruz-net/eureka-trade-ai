package com.memetrade.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.discovery.infra.JdbcDefaultFilterRepository;
import com.memetrade.testsupport.AbstractPostgresIT;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 13 of 261201-bot-delete-discovery U1 (BR3.1, BR3.2, NFR4.5): the version in force is the highest one, read from
 * the migrated table; a version out of the domain of the table is refused by the database.
 */
class DefaultFilterQueryIT extends AbstractPostgresIT {

    @Autowired
    private DefaultFilterQuery filters;

    @Autowired
    private JdbcDefaultFilterRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void theVersionInForceIsTheVersionOneOfTheMigration() {
        DefaultFilterQuery.DefaultFilter current = filters.current();

        assertThat(current.version()).isEqualTo(1);
        assertThat(current.rules())
                .extracting(DefaultFilterQuery.Rule::field)
                .containsExactly(
                        DefaultFilterQuery.Field.LIQUIDITY,
                        DefaultFilterQuery.Field.VOLUME_24H,
                        DefaultFilterQuery.Field.HOLDERS,
                        DefaultFilterQuery.Field.AGE_MINUTES,
                        DefaultFilterQuery.Field.RISK_SCORE);
        assertThat(current.rules().getLast().value()).isEqualByComparingTo("69");
        assertThat(repository.currentVersion().createdBy()).isEqualTo("migration");
    }

    @Test
    void aNewerVersionBecomesTheOneInForce() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> {
            jdbc.sql("""
                            insert into default_filter_version (version, liquidity_min, volume_24h_min, holders_min,
                                age_minutes_min, risk_score_max, risk_weight_set_version, created_by, created_at)
                            values (99, 70000, 150000, 300, 90, 60, 1, 'test', now())""").update();

            DefaultFilterQuery.DefaultFilter current = filters.current();

            assertThat(current.version()).isEqualTo(99);
            assertThat(current.rules().getFirst().value()).isEqualByComparingTo(new BigDecimal("70000"));
            status.setRollbackOnly();
        });
        assertThat(filters.current().version()).isEqualTo(1);
    }

    @Test
    void aRiskBoundAbove100IsRefusedByTheDatabase() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        transaction.executeWithoutResult(status -> jdbc.sql("""
                                insert into default_filter_version (version, liquidity_min, volume_24h_min,
                                    holders_min, age_minutes_min, risk_score_max, risk_weight_set_version, created_by,
                                    created_at)
                                values (98, 1, 1, 1, 1, 101, 1, 'test', now())""").update()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
