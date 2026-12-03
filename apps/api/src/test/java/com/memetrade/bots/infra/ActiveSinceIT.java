package com.memetrade.bots.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import com.memetrade.testsupport.U5Bots;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Step 19 of 261201-bot-delete-discovery U1 (observability-design.md OD-2): {@code bot.active_since} is the instant the
 * bot last became ACTIVE: written by {@code start} and by {@code resume}, kept by a pause and by any write while the bot
 * stays ACTIVE, never written for a bot that never became ACTIVE. It is written by the repository in SQL, so the test
 * needs the database (planned as {@code ActiveSinceTest}).
 */
class ActiveSinceIT extends AbstractU5WorkerIT {

    @Test
    void startAndResumeWriteTheInstantAndThePauseKeepsIt() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.validated(fixtures, commands, person, DiscoveryFixtures.discovery());
        Instant started = clock.instant();

        assertThat(activeSince(botId)).isNull();

        fixtures.as(person, () -> commands.start(person, botId, U5Bots.key()));
        assertThat(activeSince(botId)).isEqualTo(started);

        clock.set(started.plus(Duration.ofHours(2)));
        fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));
        assertThat(activeSince(botId)).isEqualTo(started);

        Instant resumed = started.plus(Duration.ofHours(3));
        clock.set(resumed);
        fixtures.as(person, () -> commands.resume(person, botId, U5Bots.key()));
        assertThat(activeSince(botId)).isEqualTo(resumed);
    }

    @Test
    void aWriteWhileTheBotStaysActiveKeepsTheInstant() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        Instant first = activeSince(botId);

        clock.set(clock.instant().plus(Duration.ofHours(1)));
        bots.save(fixtures.bot(person, botId).toBuilder()
                .updatedAt(clock.instant())
                .build());

        assertThat(first).isNotNull();
        assertThat(activeSince(botId)).isEqualTo(first);
    }

    private Instant activeSince(UUID botId) {
        Timestamp value = jdbc.sql("select active_since from bot where bot_id = :b")
                .param("b", botId)
                .query(Timestamp.class)
                .list()
                .get(0);
        return value == null ? null : value.toInstant();
    }
}
