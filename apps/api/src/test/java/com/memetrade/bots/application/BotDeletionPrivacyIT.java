package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.BotOwnerDataPort;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.U5Bots;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U2, Step 6: written BEFORE {@link BotDeletionService} (BR2.6, BR2.8; NFR3.10; SD-5). The
 * flow of privacy keeps seeing every bot of the person, marked or not: the access summary counts the marked bot and the
 * anonymization renames it; the mark keeps no personal data and goes with the bot when the account flow deletes it.
 */
class BotDeletionPrivacyIT extends AbstractU5IT {

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private JdbcBotRepository bots;

    @Autowired
    private BotOwnerDataPort ownerData;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private U5Bots fixtures;

    @BeforeEach
    void fixtures() {
        fixtures = new U5Bots(commands, bots, CycleAuthContext::as);
    }

    @Test
    void theAccessSummaryCountsTheMarkedBotAndTheAnonymizationRenamesIt() {
        Principal person = newPerson();
        UUID marked = fixtures.validated(person, newToken());
        UUID kept = fixtures.validated(person, newToken());
        deletions.delete(person, marked, Optional.empty(), U5Bots.key());

        assertThat(ownerData.countOwnerBots(person.tenantId(), person.userId())).isEqualTo(2);

        new TransactionTemplate(transactionManager)
                .executeWithoutResult(status -> ownerData.anonymizeOwnerBots(person.tenantId(), person.userId()));

        for (UUID botId : List.of(marked, kept)) {
            assertThat(fixtures.bot(person, botId).name())
                    .as(botId.toString())
                    .isEqualTo(BotOwnerDataPort.ANONYMIZED_BOT_NAME);
        }
        assertThat(jdbc.sql("select count(*) from bot_deletion where bot_id = :b")
                        .param("b", marked)
                        .query(Long.class)
                        .single())
                .as("the mark stays with the anonymized bot")
                .isEqualTo(1);
    }

    @Test
    void theAnonymizationStopsAMarkedBotLikeAnyOther() {
        Principal person = newPerson();
        UUID marked = fixtures.validated(person, newToken());
        deletions.delete(person, marked, Optional.empty(), U5Bots.key());

        new TransactionTemplate(transactionManager)
                .executeWithoutResult(status -> ownerData.anonymizeOwnerBots(person.tenantId(), person.userId()));

        // A VALIDATED bot stays VALIDATED under the anonymization (BR5.3 of u5-anonymization); it is renamed.
        assertThat(fixtures.bot(person, marked).status().state()).isEqualTo(BotState.VALIDATED);
        assertThat(fixtures.bot(person, marked).name()).isEqualTo(BotOwnerDataPort.ANONYMIZED_BOT_NAME);
    }

    @Test
    void theMarkKeepsOnlyIdsAndNeverAPersonalValue() {
        Principal person = newPerson();
        UUID marked = fixtures.validated(person, newToken());
        deletions.delete(person, marked, Optional.empty(), U5Bots.key());

        var row = jdbc.sql("select * from bot_deletion where bot_id = :b")
                .param("b", marked)
                .query()
                .singleRow();

        assertThat(row.keySet())
                .containsExactlyInAnyOrder(
                        "bot_id",
                        "tenant_id",
                        "deleted_at",
                        "undo_deadline",
                        "state_before_deletion",
                        "market",
                        "actor_user_id");
        assertThat(row.get("actor_user_id")).isEqualTo(person.userId());
        assertThat(row.get("tenant_id")).isEqualTo(person.tenantId());
    }

    @Test
    void deletingABotNeverTouchesTheTablesOfIdentity() {
        Principal person = newPerson();
        UUID marked = fixtures.validated(person, newToken());
        String before = identityDigest(person);

        deletions.delete(person, marked, Optional.empty(), U5Bots.key());

        assertThat(identityDigest(person)).isEqualTo(before);
    }

    private String identityDigest(Principal person) {
        return jdbc.sql("""
                        select md5(coalesce((select string_agg(u::text, '|') from app_user u where u.user_id = :u), '')
                               || coalesce((select string_agg(w::text, '|') from wallet w where w.user_id = :u), '')
                               || coalesce((select string_agg(t::text, '|') from tenant t where t.tenant_id = :t), ''))
                        """)
                .param("u", person.userId())
                .param("t", person.tenantId())
                .query(String.class)
                .single();
    }
}
