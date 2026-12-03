package com.memetrade.pnl.api;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * 261121-paper-real-unico U1, C8 (ENT-006, ADR-007): the minimal projection of a bot for the P&L; nothing of its
 * parameters, limits nor balance.
 *
 * <p>261201-bot-delete-discovery U2 (C8; BR6.1, BR6.2): {@code deletedAt} is the instant (UTC) of the deletion mark of a
 * bot marked as deleted, {@code null} otherwise; such a bot keeps its line in its own mode, without a link.
 */
public record BotEntry(
        UUID botId,
        String name,
        PnlMarket market,
        String templateId,
        BotPnlStatus status,
        Instant createdAt,
        Instant deletedAt) {

    public BotEntry {
        Objects.requireNonNull(botId, "botId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(market, "market");
        Objects.requireNonNull(templateId, "templateId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /** A bot that is not marked as deleted (every bot before the U2). */
    public BotEntry(
            UUID botId, String name, PnlMarket market, String templateId, BotPnlStatus status, Instant createdAt) {
        this(botId, name, market, templateId, status, createdAt, null);
    }

    /** The instant of the deletion mark, when the bot is marked as deleted. */
    public Optional<Instant> deletion() {
        return Optional.ofNullable(deletedAt);
    }
}
