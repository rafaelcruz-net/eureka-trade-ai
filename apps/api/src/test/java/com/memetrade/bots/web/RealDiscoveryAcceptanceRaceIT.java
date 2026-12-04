package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.memetrade.bots.application.BotCommandService;
import com.memetrade.bots.domain.BotConfigValidator.RawSelection;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.U5Bots;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 7 of 261201-bot-delete-discovery U3 (reliability-design.md RD-3; NFR4.13; security-design.md SD-1): the acceptance,
 * its event and the write of the bot live in the transaction of the command, under the lock of the bot. Two edits of
 * the same bot to the discovery with the same version, started together on two connections, end with one 200, one
 * {@code 409 BOT_CONFLICT} and exactly one new acceptance; a failure after the acceptance leaves neither the row nor the
 * event.
 */
class RealDiscoveryAcceptanceRaceIT extends AbstractSelectionRoutesIT {

    @Autowired
    private BotCommandService commands;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void twoEditsAtTheSameTimeEndWithOneAcceptance() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        long version = version(botId);

        List<Concurrently.Outcome<MockHttpServletResponse>> outcomes =
                Concurrently.run(() -> edit(guest, botId, version), () -> edit(guest, botId, version));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        List<Integer> statuses = outcomes.stream()
                .map(outcome -> outcome.value().getStatus())
                .sorted()
                .toList();
        assertThat(statuses).containsExactly(200, 409);
        MockHttpServletResponse conflict = outcomes.stream()
                .map(Concurrently.Outcome::value)
                .filter(response -> response.getStatus() == 409)
                .findFirst()
                .orElseThrow();
        assertThat(problem(conflict).get("code").asText()).isEqualTo("BOT_CONFLICT");
        assertThat(acceptanceCount(botId)).isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTED", "bot:" + botId))
                .isEqualTo(1);
        assertThat(version(botId)).isEqualTo(version + 1);
    }

    @Test
    void aFailureAfterTheAcceptanceLeavesNoRowNorEvent() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        String before = storedSelection(botId);

        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
                    commands.changeSelection(
                            guest.principal(),
                            UUID.fromString(botId),
                            new RawSelection("DISCOVERY", List.of(), List.of(), true),
                            Optional.empty(),
                            U5Bots.key());
                    throw new IllegalStateException("failure injected after the acceptance");
                }))
                .hasMessage("failure injected after the acceptance");

        assertThat(acceptanceCount(botId)).isZero();
        assertThat(OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTED", "bot:" + botId))
                .isZero();
        assertThat(storedSelection(botId)).isEqualTo(before);
    }

    private MockHttpServletResponse edit(Guest guest, String botId, long version) throws Exception {
        return call(
                guest,
                put("/api/v1/bots/" + botId + "/selection")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .header("If-Match", String.valueOf(version))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ACCEPTED_DISCOVERY));
    }

    private long acceptanceCount(String botId) {
        return jdbc.sql("select count(*) from bot_real_discovery_acceptance where bot_id = :b")
                .param("b", UUID.fromString(botId))
                .query(Long.class)
                .single();
    }
}
