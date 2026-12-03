package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import java.sql.Timestamp;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Step 9 of 261201-bot-delete-discovery U1, written BEFORE the erasure ports (NFR3.9; security-design.md SD-6): after
 * the anonymization of an account with bots in discovery, {@code cycle_selection_record} and {@code bot_creation_fact}
 * keep 0 rows of its tenant, and the rows of another tenant stay.
 */
class DiscoveryErasureIT extends AbstractAnonymizationIT {

    @Test
    void theAnonymizationErasesTheSelectionRecordsAndTheCreationFactsOfTheTenantOnly() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        UUID bot = seedBot(person, "STOPPED");
        seedDiscoveryRows(person, bot);
        Deletion other = deletionInProgress();
        Principal neighbour = other.guest().principal();
        UUID otherBot = seedBot(neighbour, "STOPPED");
        seedDiscoveryRows(neighbour, otherBot);

        anonymize(deletion);

        assertThat(rows("cycle_selection_record", person.tenantId())).isZero();
        assertThat(rows("bot_creation_fact", person.tenantId())).isZero();
        assertThat(rows("cycle_selection_record", neighbour.tenantId())).isEqualTo(2);
        assertThat(rows("bot_creation_fact", neighbour.tenantId())).isEqualTo(1);
    }

    @Test
    void theErasurePortsRunOnlyInsideTheTransactionOfTheAnonymization() {
        assertThat(erasureIsMandatory(com.memetrade.decision.api.SelectionRecordErasure.class))
                .isTrue();
        assertThat(erasureIsMandatory(com.memetrade.bots.api.CreationFactErasure.class))
                .isTrue();
    }

    private boolean erasureIsMandatory(Class<?> port) {
        Object bean = context.getBean(port);
        try {
            port.getMethod("eraseTenant", UUID.class).invoke(bean, UUID.randomUUID());
            return false;
        } catch (java.lang.reflect.InvocationTargetException outside) {
            return outside.getCause() instanceof org.springframework.transaction.IllegalTransactionStateException;
        } catch (ReflectiveOperationException missing) {
            throw new IllegalStateException(missing);
        }
    }

    private void seedDiscoveryRows(Principal person, UUID botId) {
        for (int i = 0; i < 2; i++) {
            jdbc.sql("""
                            insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at,
                                filter_kind, filter_version, risk_score_max, outcome, selected_count, selected,
                                open_position_mints)
                            values (:id, :bot, :t, 'PAPER', :at, 'DEFAULT', 1, 69, 'SELECTED', 0, '[]', '[]')
                            """)
                    .param("id", UUID.randomUUID())
                    .param("bot", botId)
                    .param("t", person.tenantId())
                    .param("at", Timestamp.from(clock.instant().minusSeconds(300L * i)))
                    .update();
        }
        jdbc.sql("""
                        insert into bot_creation_fact (bot_id, tenant_id, selection_kind_at_creation, created_at)
                        values (:bot, :t, 'DISCOVERY', :at)
                        """)
                .param("bot", botId)
                .param("t", person.tenantId())
                .param("at", Timestamp.from(clock.instant()))
                .update();
    }

    private long rows(String table, UUID tenantId) {
        return jdbc.sql("select count(*) from " + table + " where tenant_id = :t")
                .param("t", tenantId)
                .query(Long.class)
                .single();
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.context.ApplicationContext context;
}
