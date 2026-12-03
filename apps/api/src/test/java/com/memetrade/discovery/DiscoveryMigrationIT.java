package com.memetrade.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.U5Bots;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 4 of 261201-bot-delete-discovery U1 (US1.4; BR3.1, BR4.4; NFR10.1, NFR4.12): the migrations 0028 to 0031 only
 * add, the default filter v1 has the values of BR3.1, the new columns have their defaults, and the bots of before the
 * U1 keep their selection with a derived kind and no rule lost.
 */
class DiscoveryMigrationIT extends AbstractU5IT {

    @Autowired
    private com.memetrade.bots.application.BotCommandService commands;

    @Autowired
    private JdbcBotRepository bots;

    private U5Bots fixtures;

    @BeforeEach
    void fixtures() {
        fixtures = new U5Bots(commands, bots, CycleAuthContext::as);
    }

    @Test
    void theDefaultFilterVersionOneHasTheValuesOfBr31() {
        Map<String, Object> v1 = jdbc.sql("select * from default_filter_version where version = 1")
                .query()
                .singleRow();

        assertThat((BigDecimal) v1.get("liquidity_min")).isEqualByComparingTo("50000");
        assertThat((BigDecimal) v1.get("volume_24h_min")).isEqualByComparingTo("100000");
        assertThat(v1.get("holders_min")).isEqualTo(200);
        assertThat(v1.get("age_minutes_min")).isEqualTo(60);
        assertThat(((Number) v1.get("risk_score_max")).intValue()).isEqualTo(69);
        assertThat(v1.get("risk_weight_set_version")).isEqualTo(1);
        assertThat(v1.get("created_by")).isEqualTo("migration");
    }

    @Test
    void anActiveBotHasActiveSinceAfterTheStartAndADraftHasNone() {
        Principal person = newPerson();
        UUID active = fixtures.active(person, newToken());
        UUID draft = fixtures.draft(person);

        assertThat(activeSince(active)).isNotNull();
        assertThat(activeSince(draft)).isNull();
    }

    @Test
    void anObservationInsertedWithoutRecordedAtTakesTheDefaultOfTheDatabase() {
        String mint = com.memetrade.testsupport.SyntheticIds.mint();
        jdbc.sql("insert into token (chain, mint, symbol, name, decimals, first_seen_at)"
                        + " values ('solana', :m, 'DSC', 'Disc', 6, now())")
                .param("m", mint)
                .update();
        String source = jdbc.sql("select source_id from data_source order by source_id limit 1")
                .query(String.class)
                .single();
        // The INSERT of the image of before the U1: no recorded_at column.
        jdbc.sql("insert into market_observation (observation_id, chain, mint, source_id, field, status, value,"
                        + " observed_at) values (:id, 'solana', :m, :s, 'LIQUIDITY', 'KNOWN', 1, :at)")
                .param("id", UUID.randomUUID())
                .param("m", mint)
                .param("s", source)
                .param("at", java.sql.Timestamp.from(Instant.parse("2026-12-01T10:00:00Z")))
                .update();

        Instant recorded = jdbc.sql("select recorded_at from market_observation where mint = :m")
                .param("m", mint)
                .query(java.sql.Timestamp.class)
                .single()
                .toInstant();
        assertThat(recorded).isAfter(Instant.parse("2026-12-01T10:00:00Z"));
    }

    @Test
    void noColumnOfTheTablesTouchedByTheUnitWasRemoved() {
        List<String> botColumns = columns("bot");
        assertThat(botColumns)
                .contains(
                        "bot_id",
                        "tenant_id",
                        "token_selection",
                        "state",
                        "activated_at",
                        "version",
                        "market",
                        "active_since");
        assertThat(columns("market_observation"))
                .contains(
                        "observation_id",
                        "chain",
                        "mint",
                        "source_id",
                        "field",
                        "status",
                        "value",
                        "unknown_reason",
                        "observed_at",
                        "recorded_at");
        assertThat(columns("cycle_selection_record")).contains("tenant_id", "selected_count", "cycle_at");
        assertThat(columns("bot_creation_fact")).contains("selection_kind_at_creation", "created_at");
        assertThat(columns("market_token_resolved")).contains("liquidity", "liquidity_at", "resolved_at");
        assertThat(columns("market_resolved_refresh_state")).contains("watermark", "live_sources");
    }

    /** BR4.4: a bot of before the U1 with only mints reads as TOKENS, keeping its tokens. */
    @Test
    void aLegacyBotWithOnlyMintsReadsAsTokens() {
        Principal person = newPerson();
        UUID botId = fixtures.draft(person);
        legacySelection(
                botId,
                "{\"tokens\":[{\"chain\":\"solana\",\"mint\":\"Disc1111111111111111111111111111111111111\"}],"
                        + "\"rules\":[]}");

        TokenSelection read = fixtures.bot(person, botId).selection();

        assertThat(read.kind()).isEqualTo(SelectionKind.TOKENS);
        assertThat(read.tokens()).hasSize(1);
        assertThat(read.rules()).isEmpty();
    }

    /** BR4.4: mints with rules read as TOKENS and keep the rules as the complement of today. */
    @Test
    void aLegacyBotWithMintsAndRulesReadsAsTokensKeepingTheRules() {
        Principal person = newPerson();
        UUID botId = fixtures.draft(person);
        legacySelection(
                botId,
                "{\"tokens\":[{\"chain\":\"solana\",\"mint\":\"Disc1111111111111111111111111111111111111\"}],"
                        + "\"rules\":[{\"field\":\"LIQUIDITY\",\"operator\":\"GTE\",\"value\":\"10000\"}]}");

        TokenSelection read = fixtures.bot(person, botId).selection();

        assertThat(read.kind()).isEqualTo(SelectionKind.TOKENS);
        assertThat(read.rules()).hasSize(1);
    }

    /** BR4.4: only rules, even with a repeated field, read as CUSTOM_RULES without losing any rule. */
    @Test
    void aLegacyBotWithOnlyRulesAndARepeatedFieldReadsAsCustomRulesWithEveryRule() {
        Principal person = newPerson();
        UUID botId = fixtures.draft(person);
        legacySelection(
                botId,
                "{\"tokens\":[],\"rules\":["
                        + "{\"field\":\"LIQUIDITY\",\"operator\":\"GTE\",\"value\":\"10000\"},"
                        + "{\"field\":\"LIQUIDITY\",\"operator\":\"LTE\",\"value\":\"900000\"}]}");

        Bot read = fixtures.bot(person, botId);

        assertThat(read.selection().kind()).isEqualTo(SelectionKind.CUSTOM_RULES);
        assertThat(read.selection().rules()).hasSize(2);
    }

    private void legacySelection(UUID botId, String json) {
        jdbc.sql("update bot set token_selection = cast(:json as jsonb) where bot_id = :id")
                .param("json", json)
                .param("id", botId)
                .update();
    }

    private java.sql.Timestamp activeSince(UUID botId) {
        return jdbc.sql("select active_since from bot where bot_id = :id")
                .param("id", botId)
                .query((rs, n) -> java.util.Optional.ofNullable(rs.getTimestamp(1)))
                .single()
                .orElse(null);
    }

    private List<String> columns(String table) {
        return jdbc.sql("select column_name from information_schema.columns where table_name = :t")
                .param("t", table)
                .query(String.class)
                .list();
    }
}
