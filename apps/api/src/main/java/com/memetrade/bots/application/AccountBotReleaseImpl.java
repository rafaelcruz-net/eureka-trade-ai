package com.memetrade.bots.application;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.bots.api.AccountBotRelease;
import com.memetrade.bots.api.PauseReason;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotStateMachine;
import com.memetrade.bots.domain.BotStateMachine.Change;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.LockOrder;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** {@link AccountBotRelease} over the lock order, the state machine and the trail of the module (RD-2). */
@Service
public class AccountBotReleaseImpl implements AccountBotRelease {

    private final LockOrder locks;
    private final JdbcBotRepository bots;
    private final BotAudit audit;
    private final Clock clock;

    public AccountBotReleaseImpl(LockOrder locks, JdbcBotRepository bots, BotAudit audit, Clock clock) {
        this.locks = locks;
        this.bots = bots;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int pauseForRelease(UUID tenantId, UUID userId) {
        TenantScope scope = new TenantScope(tenantId, userId);
        if (!locks.lockOwnerIfPresent(scope)) {
            return 0;
        }
        Instant now = clock.instant();
        int paused = 0;
        for (Bot bot : locks.lockOwnerBots(scope)) {
            Change change = BotStateMachine.releaseByAdmin(bot.status());
            if (change.changed()) {
                bots.save(bot.withStatus(change.after(), now));
                audit.bySystem(bot.ref(), AuditActions.BOT_PAUSED, Map.of("reason", PauseReason.ADMIN_RELEASED.name()));
                paused++;
            }
        }
        return paused;
    }
}
