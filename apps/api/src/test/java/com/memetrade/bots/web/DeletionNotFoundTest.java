package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.memetrade.bots.api.BotOwnership;
import com.memetrade.bots.infra.BotDeletionMetrics;
import com.memetrade.bots.infra.BotRefusalAuditExecutor;
import com.memetrade.bots.infra.BotRefusalAuditExecutor.NotFoundPath;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U2, Step 10 (SD-2; NFR3.2, NFR3.4, NFR3.7): the path of the 404 of the deletion and of
 * the undo asks the owner query in BOTH cases (a counter on the query), audits and counts only a bot of another tenant,
 * and answers the same 404 in every case.
 */
class DeletionNotFoundTest {

    private static final Principal PERSON = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);

    private final AtomicInteger asked = new AtomicInteger();
    private final UUID strangersBot = UUID.randomUUID();
    private final BotOwnership ownership = (tenantId, botId) -> {
        asked.incrementAndGet();
        return Set.of(strangersBot).contains(botId);
    };
    private final BotRefusalAuditExecutor audit = mock(BotRefusalAuditExecutor.class);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final DeletionNotFound notFound = new DeletionNotFound(ownership, audit, new BotDeletionMetrics(meters));

    @Test
    void theOwnerQueryRunsInBothCasesOfA404() {
        notFound.refuse(PERSON, UUID.randomUUID(), NotFoundPath.BOT_DELETE);
        notFound.refuse(PERSON, strangersBot, NotFoundPath.BOT_DELETE);

        assertThat(asked).hasValue(2);
    }

    @Test
    void onlyABotOfAnotherTenantIsAuditedAndCounted() {
        UUID unknown = UUID.randomUUID();

        notFound.refuse(PERSON, unknown, NotFoundPath.BOT_UNDO);
        notFound.refuse(PERSON, strangersBot, NotFoundPath.BOT_UNDO);

        verify(audit, never()).tenantMismatch(PERSON, unknown, NotFoundPath.BOT_UNDO);
        verify(audit).tenantMismatch(PERSON, strangersBot, NotFoundPath.BOT_UNDO);
        assertThat(meters.get(BotDeletionMetrics.REFUSALS)
                        .tag("reason", "TENANT_MISMATCH")
                        .tag("operation", "UNDO")
                        .counter()
                        .count())
                .isEqualTo(1.0);
    }

    @Test
    void theAnswerIsTheSame404InEveryCase() {
        ApiException unknown = notFound.refuse(PERSON, UUID.randomUUID(), NotFoundPath.BOT_DELETE);
        ApiException stranger = notFound.refuse(PERSON, strangersBot, NotFoundPath.BOT_DELETE);

        assertThat(unknown.code()).isEqualTo(ErrorCode.NOT_FOUND).isEqualTo(stranger.code());
        assertThat(unknown.getMessage()).isEqualTo(stranger.getMessage());
        assertThat(unknown.reason()).isNull();
        assertThat(stranger.reason()).isNull();
    }
}
