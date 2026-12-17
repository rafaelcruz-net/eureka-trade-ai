package com.memetrade.bots.application;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.api.PauseReason;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotStateMachine;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * C4 {@code BotSummary}: what the list, the commands and the live channel show of a bot. {@code resumesAt} is the next
 * UTC midnight when DAILY_LOSS is the only reason (BR6.1); {@code limitsVersion} exists from VALIDATED on.
 */
@io.swagger.v3.oas.annotations.media.Schema(name = "BotSummary")
public record BotSummaryView(
        @io.swagger.v3.oas.annotations.media.Schema(
                requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED)
        UUID botId,

        @io.swagger.v3.oas.annotations.media.Schema(
                requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED)
        String name,

        @io.swagger.v3.oas.annotations.media.Schema(
                requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                allowableValues = {"PAPER", "REAL"},
                deprecated = true,
                description = "Obsoleto: sempre igual a market (FR2.4, ADR-009). Leia market")
        String mode,

        @io.swagger.v3.oas.annotations.media.Schema(
                requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED)
        BotState state,

        @io.swagger.v3.oas.annotations.media.Schema(
                requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED)
        List<PauseReason> pauseReasons,

        Instant resumesAt,
        Integer draftStep,
        Integer limitsVersion,
        String templateId,
        Instant updatedAt,

        @io.swagger.v3.oas.annotations.media.Schema(
                requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                allowableValues = {"PAPER", "REAL"},
                description = "261113-trading-real-bot U4 (BR1.1): mercado do bot, fixo desde a criação")
        String market,

        @io.swagger.v3.oas.annotations.media.Schema(
                allowableValues = {"HARD_DELETE", "MARK", "REFUSED"},
                description = "261201-bot-delete-discovery U2 (BR7.1): o que a exclusão faria agora; calculado na"
                        + " leitura, a exclusão confere tudo de novo")
        String deletionKind,

        @io.swagger.v3.oas.annotations.media.Schema(
                allowableValues = {"DISCOVERY", "CUSTOM_RULES", "TOKENS"},
                description = "261213-canvas-fidelity U3 (BR1.8): tipo da seleção, calculado na leitura")
        String selectionKind,

        @io.swagger.v3.oas.annotations.media.Schema(
                description = "261216-web-canvas-fidelity U2 (C1, BR2.4): só a lista de bots preenche; as demais"
                        + " respostas o omitem")
        BotLastOrderView lastOrder) {

    /** The summary without {@code lastOrder} (the commands, the deletion, the idempotent replays, the live channel). */
    public static BotSummaryView of(Bot bot, Instant now) {
        return new BotSummaryView(
                bot.botId(),
                bot.name(),
                // 261121-paper-real-unico U1 (BR1.3, ADR-009): the deprecated mode is always the market.
                bot.market().name(),
                bot.status().state(),
                bot.status().orderedReasons(),
                BotStateMachine.resumesAt(bot.status(), now).orElse(null),
                bot.draftStep(),
                bot.currentLimitsVersion().orElse(null),
                bot.templateId().name(),
                bot.updatedAt(),
                bot.market().name(),
                com.memetrade.bots.domain.BotDeletionPolicy.kindOf(
                                bot.market(),
                                bot.status().state(),
                                bot.currentLimitsVersion().isPresent())
                        .name(),
                // 261213-canvas-fidelity U3 (BR1.8, BR1.9): read from the bot already loaded, no new query; a new
                // draft starts with TokenSelection.empty(), so DISCOVERY.
                bot.selection().kind().name(),
                null);
    }

    /** 261216-web-canvas-fidelity U2 (C1): the same summary with the last order of the list. */
    public BotSummaryView withLastOrder(BotLastOrderView last) {
        return new BotSummaryView(
                botId,
                name,
                mode,
                state,
                pauseReasons,
                resumesAt,
                draftStep,
                limitsVersion,
                templateId,
                updatedAt,
                market,
                deletionKind,
                selectionKind,
                last);
    }
}
