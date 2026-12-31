package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.api.AccountRef;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.testsupport.AbstractU7IT;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestRegistrations;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261211-canvas-charts U1, Step 9 (C8; BR1.5, BR4.2, BR4.4; NFR4.3, NFR5.4; US4.1): the query of the accounts with a
 * PAPER bot, outside the tenant, on the real PostgreSQL. It includes the deleted PAPER bots, leaves out the drafts, the
 * REAL-only accounts and the anonymized accounts, returns only identifiers and pages by cursor without repeating nor
 * losing an account, even when a raw page holds only anonymized accounts.
 */
@Tag("u1-pnl-chart")
class BotDirectoryAccountsWithPaperBotsIT extends AbstractU7IT {

    @Autowired
    private BotDirectory directory;

    @Test
    void anAccountWithAnActivePaperBotIsIncludedAndARealOnlyAccountIsNot() {
        Principal paper = newPerson();
        Principal real = newPerson();
        bot(paper, "ACTIVE", "PAPER");
        bot(real, "ACTIVE", "REAL");

        Set<AccountRef> all = walk(200);

        assertThat(all).contains(ref(paper));
        assertThat(all).doesNotContain(ref(real));
    }

    @Test
    void anAccountWhoseOnlyPaperBotIsDeletedIsIncluded() {
        Principal person = newPerson();
        UUID bot = bot(person, "STOPPED", "PAPER");
        jdbc.sql("""
                        insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                                                  market, actor_user_id)
                        values (:b, :t, :at, :deadline, 'STOPPED', 'PAPER', :u)""")
                .param("b", bot)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("at", Timestamp.from(Instant.parse("2026-10-27T10:00:00Z")))
                .param("deadline", Timestamp.from(Instant.parse("2026-10-27T10:00:15Z")))
                .update();

        assertThat(walk(200)).contains(ref(person));
    }

    @Test
    void anAccountWithOnlyADraftIsLeftOut() {
        Principal person = newPerson();
        bot(person, "DRAFT", "PAPER");

        assertThat(walk(200)).doesNotContain(ref(person));
    }

    @Test
    void anAnonymizedAccountIsLeftOut() {
        Principal person = newPerson();
        bot(person, "ACTIVE", "PAPER");
        TestAccounts.setUserStatus(jdbc, person.userId(), "ANONYMIZED");

        assertThat(walk(200)).doesNotContain(ref(person));
    }

    @Test
    void theCursorWalksEveryAccountOnceInOrderWithOnlyIdentifiers() {
        List<AccountRef> mine = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Principal person = newPerson();
            bot(person, "ACTIVE", "PAPER");
            bot(person, "PAUSED", "PAPER");
            mine.add(ref(person));
        }

        List<AccountRef> walked = walkInOrder(3);

        assertThat(walked).containsAll(mine);
        assertThat(new HashSet<>(walked)).as("no account twice").hasSameSizeAs(walked);
        assertThat(AccountRef.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .containsExactly("tenantId", "userId");
    }

    @Test
    void aRawPageOfAnonymizedAccountsNeverEndsTheWalkEarly() {
        Principal tenant = newPerson();
        UUID base = UUID.randomUUID();
        long low = base.getLeastSignificantBits() & ~0xFFL & Long.MAX_VALUE;
        UUID before = new UUID(base.getMostSignificantBits(), low);
        UUID anonymized = new UUID(base.getMostSignificantBits(), low + 1);
        UUID kept = new UUID(base.getMostSignificantBits(), low + 2);
        person(tenant.tenantId(), anonymized, "ANONYMIZED");
        person(tenant.tenantId(), kept, "ACTIVE");
        bot(new Principal(tenant.tenantId(), anonymized, tenant.role()), "ACTIVE", "PAPER");
        bot(new Principal(tenant.tenantId(), kept, tenant.role()), "ACTIVE", "PAPER");

        List<AccountRef> page =
                directory.accountsWithPaperBots(1, Optional.of(new AccountRef(tenant.tenantId(), before)));

        assertThat(page).containsExactly(new AccountRef(tenant.tenantId(), kept));
    }

    // ----- helpers

    private Set<AccountRef> walk(int limit) {
        return new HashSet<>(walkInOrder(limit));
    }

    private List<AccountRef> walkInOrder(int limit) {
        List<AccountRef> all = new ArrayList<>();
        Optional<AccountRef> after = Optional.empty();
        List<AccountRef> page;
        do {
            page = directory.accountsWithPaperBots(limit, after);
            assertThat(page.size()).isLessThanOrEqualTo(limit);
            all.addAll(page);
            after = page.isEmpty() ? after : Optional.of(page.getLast());
        } while (page.size() == limit);
        return all;
    }

    private static AccountRef ref(Principal person) {
        return new AccountRef(person.tenantId(), person.userId());
    }

    private void person(UUID tenantId, UUID userId, String status) {
        jdbc.sql("""
                        insert into app_user (user_id, tenant_id, role, status, created_at)
                        values (:id, :tenant, 'BETA_USER', :status, now())""")
                .param("id", userId)
                .param("tenant", tenantId)
                .param("status", status)
                .update();
        if ("ACTIVE".equals(status)) {
            TestRegistrations.insert(jdbc, tenantId, userId);
        }
    }

    private UUID bot(Principal person, String state, String market) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        values (:b, :t, :u, 'Bot sintetico', 'MOMENTUM_VOLUME', 'v1', 'ACTIVE', clock_timestamp(),
                          clock_timestamp(), :market)""")
                .param("b", botId)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("market", market)
                .update();
        if (!"ACTIVE".equals(state)) {
            jdbc.sql("""
                            update bot set state = :state,
                              stopped_at = case when :state = 'STOPPED' then now() else stopped_at end,
                              pause_reasons = case when :state = 'PAUSED' then 'PERSON' else pause_reasons end
                            where bot_id = :b""").param("state", state).param("b", botId).update();
        }
        return botId;
    }
}
