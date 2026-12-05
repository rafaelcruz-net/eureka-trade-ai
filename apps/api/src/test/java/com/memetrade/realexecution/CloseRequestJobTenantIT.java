package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.realexecution.api.PositionClose;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 7, written BEFORE the code (security-design.md SD-1; NFR3.11; team.md "tarefas em
 * segundo plano que também validam o tenant"): the job uses only the tenant, the person and the bot recorded in the
 * item, and checks again that the bot is a stopped REAL bot of that person. An item whose bot is of another account,
 * or is no longer a stopped REAL bot, ends without any read of positions and without any order.
 */
class CloseRequestJobTenantIT extends AbstractRealCloseIT {

    @Test
    void anItemWhoseBotIsOfAnotherAccountIsNeverReadNorSold() {
        Stopped mine = stoppedWith(UNITS);
        Stopped theirs = stoppedWith(UNITS);
        // An item that names the bot of another account with the tenant and the person of this one.
        UUID requestId = request(mine.setup(), theirs.botId(), List.of(new PositionClose.Item(theirs.mint(), UNITS)));
        CountingSource source = new CountingSource().available(theirs.mint(), UNITS);

        job(source).runOnce();

        assertThat(source.calls).hasValue(0);
        assertThat(orders(requestId)).isEmpty();
        assertThat(item(requestId, theirs.mint())).startsWith("true|POSITIONS_UNAVAILABLE");
    }

    @Test
    void anItemWhoseBotIsNoLongerAStoppedRealBotIsNeverReadNorSold() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        jdbc.sql("update bot set state = 'ACTIVE' where bot_id = :b")
                .param("b", stopped.botId())
                .update();
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);

        job(source).runOnce();

        assertThat(source.calls).hasValue(0);
        assertThat(orders(requestId)).isEmpty();
        assertThat(item(requestId, stopped.mint())).startsWith("true|POSITIONS_UNAVAILABLE");
    }

    @Test
    void theStatusOfARequestIsNeverReadWithAnotherTenantOrAnotherBot() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);

        assertThat(positionClose.status(stopped.setup().tenantId(), stopped.botId(), requestId))
                .isPresent();
        assertThat(positionClose.status(UUID.randomUUID(), stopped.botId(), requestId))
                .isEmpty();
        assertThat(positionClose.status(stopped.setup().tenantId(), UUID.randomUUID(), requestId))
                .isEmpty();
        assertThat(positionClose.hasOpen(UUID.randomUUID(), stopped.botId())).isFalse();
        assertThat(positionClose.hasOpen(stopped.setup().tenantId(), stopped.botId()))
                .isTrue();
    }
}
