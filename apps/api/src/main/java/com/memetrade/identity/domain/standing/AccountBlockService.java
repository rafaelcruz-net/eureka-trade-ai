package com.memetrade.identity.domain.standing;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AccountBlocks;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link AccountBlocks} (261229-cadastro-usuario U7, RD-1, RD-2). The caller guides the transaction, because the key,
 * the bots and the reason of an unblock are of other modules; the hold of the account, the row and the event are here.
 */
public class AccountBlockService implements AccountBlocks {

    private final AdminAccess admins;
    private final AccountHold accounts;
    private final AccountBlockStore blocks;
    private final Function<byte[], String> bodyMark;
    private final AuditEventPublisher audit;
    private final Clock clock;

    public AccountBlockService(
            AdminAccess admins,
            AccountHold accounts,
            AccountBlockStore blocks,
            Function<byte[], String> bodyMark,
            AuditEventPublisher audit,
            Clock clock) {
        this.admins = admins;
        this.accounts = accounts;
        this.blocks = blocks;
        this.bodyMark = bodyMark;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Outcome block(UUID userId, String reason, Principal administrator, String correlationId) {
        requireAdministrator(administrator);
        Optional<Held> held = hold(userId);
        if (held.isEmpty()) {
            return new Outcome.NotFound();
        }
        Held account = held.get();
        if (!account.isGuest()) {
            return new Outcome.AdministratorAccount();
        }
        if (account.facts().blocked()) {
            return new Outcome.AlreadySo();
        }
        Instant now = now();
        blocks.insert(account.tenantId(), userId, reason, administrator.userId(), now);
        publish(AuditActions.ACCOUNT_BLOCKED, userId, administrator, correlationId, now);
        return new Outcome.Changed(account.tenantId());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Outcome unblock(UUID userId, Principal administrator, String correlationId) {
        requireAdministrator(administrator);
        Optional<Held> held = hold(userId).filter(Held::isGuest);
        if (held.isEmpty()) {
            return new Outcome.NotFound();
        }
        Held account = held.get();
        if (!account.facts().blocked()) {
            return new Outcome.AlreadySo();
        }
        blocks.erase(account.tenantId(), userId);
        publish(AuditActions.ACCOUNT_UNBLOCKED, userId, administrator, correlationId, now());
        return new Outcome.Changed(account.tenantId());
    }

    @Override
    public String digestOf(byte[] body) {
        return bodyMark.apply(body);
    }

    private record Held(UUID tenantId, AccountFacts facts) {
        boolean isGuest() {
            return facts.role() == Role.BETA_USER;
        }
    }

    /** The account in use, held and only then read: what was true before the wait says nothing. */
    private Optional<Held> hold(UUID userId) {
        return blocks.tenantOf(userId).flatMap(tenant -> accounts.holdExclusively(tenant, userId)
                .filter(AccountFacts::inUse)
                .map(facts -> new Held(tenant, facts)));
    }

    private void publish(String action, UUID userId, Principal administrator, String correlationId, Instant now) {
        audit.publish(AuditEventCommand.admin(
                administrator.userId(), action, "user:" + userId, correlationId, now, Map.of()));
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private void requireAdministrator(Principal principal) {
        if (principal == null || !admins.isAdministrator(principal)) {
            throw new ApiException(ErrorCode.FORBIDDEN_ROLE, "Only an administrator can block or unblock an account.");
        }
    }
}
