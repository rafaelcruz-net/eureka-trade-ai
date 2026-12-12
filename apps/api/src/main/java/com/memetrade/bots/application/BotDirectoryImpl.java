package com.memetrade.bots.application;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.JdbcBotRepository.DirectoryRow;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.pnl.api.BotEntry;
import com.memetrade.pnl.api.BotPnlStatus;
import com.memetrade.pnl.api.PnlMarket;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * 261121-paper-real-unico U1, C8 (BR4.1, BR8.1, BR8.2; ADR-007): the adapter of the {@code bots} module behind the port
 * {@link BotDirectory} that the P&L declares. ACTIVE and CLOSING_PENDING become ACTIVE, PAUSED stays PAUSED, STOPPED
 * becomes REMOVED (a removed bot keeps its P&L); DRAFT and VALIDATED never appear. Filtered by tenant and person; a bot
 * of somebody else is simply absent. Read only, in the transaction of the caller.
 */
@Component
public class BotDirectoryImpl implements BotDirectory, com.memetrade.bots.api.BotOwnership {

    private final JdbcBotRepository bots;
    private final com.memetrade.identity.api.AccountAnonymizationPort accounts;

    public BotDirectoryImpl(JdbcBotRepository bots, com.memetrade.identity.api.AccountAnonymizationPort accounts) {
        this.bots = bots;
        this.accounts = accounts;
    }

    /**
     * 261211-canvas-charts U1, C8 (BR1.5, BR4.2, BR4.4; NFR4.3, NFR5.4): the accounts with a PAPER bot of the module,
     * outside the tenant, without the anonymized ones. The status of an account belongs to identity, so the anonymized
     * accounts of each raw page are left out through its public port ({@code anonymizedAmong}), never by reading its
     * table; the raw pages go on from the last raw account until {@code limit} accounts are kept or the bots end, so a
     * page made only of anonymized accounts never ends the walk of the pass early. Only identifiers.
     */
    @Override
    public java.util.List<com.memetrade.pnl.api.AccountRef> accountsWithPaperBots(
            int limit, Optional<com.memetrade.pnl.api.AccountRef> after) {
        if (limit < 1) {
            throw new IllegalArgumentException("The page of accounts has at least one account");
        }
        java.util.List<com.memetrade.pnl.api.AccountRef> kept = new java.util.ArrayList<>(limit);
        Optional<com.memetrade.pnl.api.AccountRef> cursor = after;
        while (kept.size() < limit) {
            java.util.List<com.memetrade.pnl.api.AccountRef> raw = bots.accountsWithPaperBots(limit, cursor);
            if (raw.isEmpty()) {
                break;
            }
            java.util.Set<UUID> anonymized = accounts.anonymizedAmong(
                    raw.stream().map(com.memetrade.pnl.api.AccountRef::userId).toList());
            for (com.memetrade.pnl.api.AccountRef account : raw) {
                if (!anonymized.contains(account.userId())) {
                    kept.add(account);
                    if (kept.size() == limit) {
                        return kept;
                    }
                }
            }
            if (raw.size() < limit) {
                break;
            }
            cursor = Optional.of(raw.getLast());
        }
        return kept;
    }

    @Override
    public List<BotEntry> botsOf(UUID tenantId, UUID userId, PnlMarket market) {
        return bots.directory(scope(tenantId, userId), Optional.of(market.name()), Optional.empty()).stream()
                .map(BotDirectoryImpl::entry)
                .toList();
    }

    @Override
    public Optional<BotEntry> botOf(UUID tenantId, UUID userId, UUID botId) {
        return bots.directory(scope(tenantId, userId), Optional.empty(), Optional.of(botId)).stream()
                .findFirst()
                .map(BotDirectoryImpl::entry);
    }

    /**
     * 261121-paper-real-unico U3 (F-2): by the primary key, in the read-only transaction of the request; a boolean.
     * Since 261201-bot-delete-discovery U2 (ADR-006) the method of {@code bots.api.BotOwnership}.
     */
    @Override
    public boolean ownedByAnotherTenant(UUID tenantId, UUID botId) {
        return bots.ownedByAnotherTenant(tenantId, botId);
    }

    /** BR4.1: the state of a bot reduced for the P&L. */
    static BotPnlStatus status(BotState state) {
        return switch (state) {
            case ACTIVE, CLOSING_PENDING -> BotPnlStatus.ACTIVE;
            case PAUSED -> BotPnlStatus.PAUSED;
            case STOPPED -> BotPnlStatus.REMOVED;
            case DRAFT, VALIDATED -> throw new IllegalArgumentException("A draft never enters the P&L");
        };
    }

    private static BotEntry entry(DirectoryRow row) {
        return new BotEntry(
                row.botId(),
                row.name(),
                PnlMarket.valueOf(row.market()),
                row.templateId(),
                status(row.state()),
                row.createdAt(),
                row.deletedAt());
    }

    private static TenantScope scope(UUID tenantId, UUID userId) {
        return new TenantScope(tenantId, userId);
    }
}
