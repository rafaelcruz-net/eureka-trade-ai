package com.memetrade.bots.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.bots.application.BotQueries;
import com.memetrade.bots.application.BotSummaryView;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotConfigValidator;
import com.memetrade.bots.domain.BotLimits;
import com.memetrade.bots.domain.ParameterSpec;
import com.memetrade.bots.domain.StrategyTemplate;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.decision.infra.JdbcDecisionRepository.StoredDecision;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The bodies of C4 (contract-summary.md), with the U5 additions. Every decimal travels as TEXT ({@code DecimalString});
 * the request bodies reject undeclared fields ({@code fail-on-unknown-properties}, NFR6.2).
 */
final class BotDtos {

    private BotDtos() {}

    private static final ObjectMapper TREES = new ObjectMapper();

    @Schema(name = "CreateBotRequest")
    record CreateBotRequest(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String templateId,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 60)
            String name,

            @Schema(
                    allowableValues = {"PAPER", "REAL"},
                    description = "Modo do bot, fixo depois da criação (FR1.4). O app novo sempre envia; ausente vale"
                            + " PAPER, para os clientes antigos. REAL só com a elegibilidade disponível no comando")
            String market) {}

    /** 261121-paper-real-unico U1 (C2, BR2.1, BR2.2): the REAL eligibility of the screen; never authorizes trading. */
    @Schema(name = "RealEligibility")
    record RealEligibilityDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            boolean available,

            @Schema(
                    description = "Só quando available = false: o motivo mais forte",
                    allowableValues = {"KILL_SWITCH", "REAL_DISABLED", "WALLET_INACTIVE", "NOT_RELEASED", "QUARANTINE"})
            String reason,

            @Schema(
                    format = "date-time",
                    description = "Só em QUARANTINE: o instante UTC em que a liberação passa a valer (OQ2)")
            Instant effectiveAt,

            @Schema(
                    description = "Só em WALLET_INACTIVE: a ação que a tela oferece",
                    allowableValues = {"ACTIVATE_BOT_WALLET"})
            String action) {

        static RealEligibilityDto of(com.memetrade.bots.domain.RealEligibility eligibility) {
            return new RealEligibilityDto(
                    eligibility.available(),
                    eligibility.reason().map(Enum::name).orElse(null),
                    eligibility.effectiveAt().orElse(null),
                    eligibility.action().map(Enum::name).orElse(null));
        }
    }

    @Schema(name = "TokenRef")
    record TokenDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String chain,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String mint) {}

    @Schema(name = "TokenRule")
    record RuleDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"LIQUIDITY", "VOLUME_24H", "HOLDERS", "AGE_MINUTES", "RISK_SCORE"})
            String field,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"GTE", "LTE"})
            String operator,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^-?\\d+(\\.\\d+)?$")
            String value) {}

    /**
     * The selection of a bot. 261201-bot-delete-discovery U1 (BR1.2, BR4.1, BR4.4): {@code kind} is always answered;
     * a request without it (the clients of before the U1) has it derived from what it carries.
     */
    @Schema(name = "TokenSelection")
    record SelectionDto(
            @Schema(
                    allowableValues = {"DISCOVERY", "CUSTOM_RULES", "TOKENS"},
                    description = "261201-bot-delete-discovery U1: DISCOVERY usa o filtro padrão vigente, sem tokens"
                            + " nem regras; CUSTOM_RULES usa de 1 a 5 regras próprias, uma por campo; TOKENS usa de 1"
                            + " a 10 tokens. Sempre enviado na resposta; ausente no pedido, é derivado")
            String kind,

            List<TokenDto> tokens,

            List<RuleDto> rules,

            @Schema(
                    description =
                            "261201-bot-delete-discovery U3: só no pedido de PUT /bots/{botId}/selection de um bot"
                                    + " do modo real com DISCOVERY, o aceite de que o bot escolhe sozinho os tokens que compra;"
                                    + " exigido true a cada gravação (senão 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED) e ignorado"
                                    + " nos demais casos. Nunca vem na resposta")
            Boolean realDiscoveryAccepted) {

        BotConfigValidator.RawSelection raw() {
            return new BotConfigValidator.RawSelection(
                    kind,
                    tokens == null
                            ? List.of()
                            : tokens.stream()
                                    .map(t -> new BotConfigValidator.RawToken(t.chain(), t.mint()))
                                    .toList(),
                    rules == null
                            ? List.of()
                            : rules.stream()
                                    .map(r -> new BotConfigValidator.RawRule(r.field(), r.operator(), r.value()))
                                    .toList(),
                    realDiscoveryAccepted);
        }

        static SelectionDto of(TokenSelection selection) {
            return new SelectionDto(
                    selection.kind().name(),
                    selection.tokens().stream()
                            .map(t -> new TokenDto(t.chain(), t.mint()))
                            .toList(),
                    selection.rules().stream()
                            .map(r -> new RuleDto(
                                    r.field().name(),
                                    r.operator().name(),
                                    r.value().toPlainString()))
                            .toList(),
                    null);
        }
    }

    /** C4 {@code BotLimits}: {@code maxDrawdown} and {@code maxSlippage} are percentage points. */
    @Schema(name = "BotLimits")
    record LimitsDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String maxOrderSize,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String maxTokenExposure,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String maxTotalExposure,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String maxDailyLoss,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Percentual")
            String maxDrawdown,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Percentual")
            String maxSlippage,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String minLiquidity,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1")
            Long minIntervalSeconds) {

        BotConfigValidator.RawLimits raw() {
            return new BotConfigValidator.RawLimits(
                    maxOrderSize,
                    maxTokenExposure,
                    maxTotalExposure,
                    maxDailyLoss,
                    maxDrawdown,
                    maxSlippage,
                    minLiquidity,
                    minIntervalSeconds);
        }

        static LimitsDto of(BotLimits limits) {
            return new LimitsDto(
                    limits.maxOrderSize().toPlainString(),
                    limits.maxTokenExposure().toPlainString(),
                    limits.maxTotalExposure().toPlainString(),
                    limits.maxDailyLoss().toPlainString(),
                    limits.maxDrawdownPct().toPlainString(),
                    limits.maxSlippagePct().toPlainString(),
                    limits.minLiquidity().toPlainString(),
                    limits.minIntervalSeconds());
        }
    }

    @Schema(name = "DraftStepRequest")
    record DraftRequest(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", maximum = "4")
            Integer step,

            Map<String, String> parameters,
            SelectionDto tokenSelection,
            LimitsDto limits,
            String virtualBalance,

            @Schema(
                    description =
                            "261201-bot-delete-discovery U3: lido só na etapa 3 (validação) de um rascunho do modo"
                                    + " real com DISCOVERY, o aceite de que o bot escolhe sozinho os tokens que compra; exigido"
                                    + " true (senão 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED) e ignorado nas demais etapas e casos")
            Boolean realDiscoveryAccepted) {}

    @Schema(name = "StrategyParameter")
    record ParameterDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String key,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String label,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String unit,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, name = "default")
            @com.fasterxml.jackson.annotation.JsonProperty("default")
            String defaultValue,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String min,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String max,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String step) {

        static ParameterDto of(ParameterSpec spec) {
            return new ParameterDto(
                    spec.key(),
                    spec.label(),
                    spec.unit(),
                    spec.defaultValue().toPlainString(),
                    spec.min().toPlainString(),
                    spec.max().toPlainString(),
                    spec.step().toPlainString());
        }
    }

    @Schema(name = "StrategyTemplate")
    record TemplateDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String templateId,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String name,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String description,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String version,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<ParameterDto> parameters) {

        static TemplateDto of(StrategyTemplate template) {
            return new TemplateDto(
                    template.templateId().name(),
                    template.name(),
                    template.description(),
                    template.version(),
                    template.parameters().stream().map(ParameterDto::of).toList());
        }
    }

    @Schema(name = "BotPage")
    record BotPageDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<BotSummaryView> items,

            @JsonInclude(JsonInclude.Include.ALWAYS)
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true)
            String nextCursor,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            long activeCount,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int activeLimit,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    minimum = "0",
                    description =
                            "261121-paper-real-unico U3 (BR1.5): bots da pessoa que passam pelos filtros da página"
                                    + " (estado e modo); contagem de bots, nunca de dinheiro")
            long matchingCount,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    minimum = "0",
                    description = "261121-paper-real-unico U3 (BR1.3): todos os bots da pessoa, sem filtro")
            long totalCount,

            // 261121-paper-real-unico U4 (C7, BR5.3, conflito 2 do plano): always sent by the server, out of
            // `required` so the type generated for the web accepts the answer of an api before the U4 (NFR6.2).
            @JsonInclude(JsonInclude.Include.ALWAYS)
            @Schema(
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                    description = "261121-paper-real-unico U4 (C7, BR5.3): a flag de quantidade própria do REAL na"
                            + " API; com true, cada bot real vende só a quantidade que ele mesmo comprou. Sempre"
                            + " enviado pelo servidor, false por padrão; não depende do filtro, do modo nem da pessoa")
            boolean realOwnQuantitySell) {}

    /** U5 addition to C4: one bot with its draft and limits, for the wizard (AC4.4.1) and the bot screen (BR6.2). */
    @Schema(name = "BotDetail")
    record BotDetailDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            UUID botId,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String name,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"PAPER", "REAL"},
                    deprecated = true,
                    description = "Obsoleto: sempre igual a market (FR2.4, ADR-009). Leia market")
            String mode,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"PAPER", "REAL"},
                    description = "261113-trading-real-bot U4 (U4-NFR8.5): mercado do bot, fixado na criação")
            String market,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String state,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<String> pauseReasons,

            Instant resumesAt,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int draftStep,

            Integer limitsVersion,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String templateId,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String templateVersion,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            Map<String, String> parameters,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            SelectionDto tokenSelection,

            String virtualBalance,
            LimitsDto limits,
            Instant activatedAt,
            Instant stoppedAt,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            Instant updatedAt,

            // 261201-bot-delete-discovery U1 (BR4.3, NFR5.10): always sent, out of `required` so the generated type
            // accepts the answer of an api before the U1; the screen sends it back in If-Match on PUT /selection.
            @Schema(
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                    minimum = "0",
                    description = "261201-bot-delete-discovery U1: versão do bot vista pela tela; enviada de volta no"
                            + " If-Match de PUT /bots/{botId}/selection")
            long version,

            @Schema(
                    allowableValues = {"HARD_DELETE", "MARK", "REFUSED"},
                    description = "261201-bot-delete-discovery U2 (BR7.1): o que a exclusão faria agora; calculado na"
                            + " leitura, a exclusão confere tudo de novo")
            String deletionKind,

            @Schema(
                    nullable = true,
                    format = "uuid",
                    description = "261201-bot-delete-discovery U4: o pedido de encerramento das posições REAL ainda"
                            + " aberto (alguma posição em CLOSING); null quando não há, e sempre null no PAPER")
            @JsonInclude(JsonInclude.Include.ALWAYS)
            UUID openCloseRequestId) {

        static BotDetailDto of(BotQueries.BotDetail detail, Instant now) {
            Bot bot = detail.bot();
            BotSummaryView summary = BotSummaryView.of(bot, now);
            Map<String, String> parameters = new LinkedHashMap<>();
            bot.parameters().forEach((key, value) -> parameters.put(key, value.toPlainString()));
            return new BotDetailDto(
                    bot.botId(),
                    bot.name(),
                    // 261121-paper-real-unico U1 (BR1.3, ADR-009): the deprecated mode is always the market.
                    bot.market().name(),
                    bot.market().name(),
                    bot.status().state().name(),
                    summary.pauseReasons().stream().map(Enum::name).toList(),
                    summary.resumesAt(),
                    bot.draftStep(),
                    bot.currentLimitsVersion().orElse(null),
                    bot.templateId().name(),
                    bot.templateVersion(),
                    parameters,
                    SelectionDto.of(bot.selection()),
                    bot.virtualBalance().map(v -> v.toPlainString()).orElse(null),
                    detail.limits().map(LimitsDto::of).orElse(null),
                    bot.activatedAt().orElse(null),
                    bot.stoppedAt().orElse(null),
                    bot.updatedAt(),
                    bot.version(),
                    summary.deletionKind(),
                    detail.openCloseRequestId().orElse(null));
        }
    }

    /**
     * 261201-bot-delete-discovery U2 (C2, functional-spec.md section 5): the RFC 7807 problem of a refused deletion,
     * {@code 409 BOT_DELETE_NOT_ALLOWED} or {@code 409 REAL_DELETE_NOT_AVAILABLE}, with the extensions {@code reason},
     * {@code state} and {@code openPositions}; never a name nor a key.
     */
    @Schema(name = "BotDeletionRefusedProblem")
    record DeletionRefusedProblemDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            java.net.URI type,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String title,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int status,

            String detail,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description =
                            "REAL_DELETE_NOT_AVAILABLE não é mais devolvido desde a U4 (261201-bot-delete-discovery)",
                    allowableValues = {"BOT_DELETE_NOT_ALLOWED", "REAL_DELETE_NOT_AVAILABLE"})
            String code,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String correlationId,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "REAL_NOT_AVAILABLE não é mais devolvido desde a U4 (261201-bot-delete-discovery);"
                            + " CLOSE_PENDING e ORDER_IN_PROGRESS são do bot REAL",
                    allowableValues = {
                        "STATE_ACTIVE",
                        "STATE_PAUSED",
                        "STATE_CLOSING_PENDING",
                        "OPEN_POSITION",
                        "REAL_NOT_AVAILABLE",
                        "CLOSE_PENDING",
                        "ORDER_IN_PROGRESS"
                    })
            String reason,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"DRAFT", "VALIDATED", "ACTIVE", "PAUSED", "CLOSING_PENDING", "STOPPED"})
            String state,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    minimum = "0",
                    description = "Posições abertas (PAPER: abertas ou com fechamento pendente; REAL: com 1 unidade"
                            + " base ou mais); 0 quando não se aplica")
            int openPositions) {}

    /**
     * 261201-bot-delete-discovery U4 (C4; review iteration 1, finding 3): the RFC 7807 problem of a refused close
     * request, with the request already open in {@code requestId} for {@code CLOSE_REQUEST_ALREADY_OPEN} (absent
     * otherwise), so the screen follows that request.
     */
    @Schema(name = "CloseRequestRefusedProblem")
    record CloseRefusedProblemDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            java.net.URI type,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String title,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int status,

            String detail,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {
                        "BOT_STATE_FORBIDS_CLOSE",
                        "REAL_DISABLED",
                        "CLOSE_REQUEST_ALREADY_OPEN",
                        "ORDER_IN_PROGRESS",
                        "NO_OPEN_POSITIONS"
                    })
            String code,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String correlationId,

            @Schema(format = "uuid", description = "O pedido já aberto; só em CLOSE_REQUEST_ALREADY_OPEN")
            @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
            java.util.UUID requestId) {}

    /**
     * 261201-bot-delete-discovery U4 (review iteration 1, finding 2; F6 item 1, BR5.2): the open REAL positions of a
     * stopped bot with the quantity of the bot available now, read as the request reads them, before the request.
     */
    @Schema(name = "CloseRequestPreview")
    record CloseRequestPreviewDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            java.util.List<CloseRequestPreviewPositionDto> positions) {}

    /** One open position of the preview; base units as text (exact, never a float). */
    @Schema(name = "CloseRequestPreviewPosition")
    record CloseRequestPreviewPositionDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String mint,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    pattern = "^[0-9]+$",
                    description = "Quantidade do próprio bot disponível agora, em unidades base do token; 0 quando"
                            + " a posição está em venda")
            String availableBaseUnits) {}

    /**
     * 261201-bot-delete-discovery U4 (contract C2/C4 {@code CloseRequest}; BR1.9): the close request of a REAL bot,
     * computed from its items and orders.
     */
    @Schema(name = "CloseRequest")
    record CloseRequestDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "uuid")
            java.util.UUID requestId,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"OPEN", "COMPLETED", "PARTIALLY_FAILED"})
            String status,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            java.util.List<CloseRequestPositionDto> positions,

            @Schema(nullable = true, description = "A versão nova do bot depois do pedido (só no 202); null na leitura")
            Long botVersion) {}

    /** 261201-bot-delete-discovery U4: one position of a close request. */
    @Schema(name = "CloseRequestPosition")
    record CloseRequestPositionDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String mint,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"CLOSING", "CLOSED", "FAILED", "NO_ROUTE"})
            String status,

            @Schema(
                    nullable = true,
                    description = "O código da venda (RealFailureCode) ou o motivo do item (OTHER_SALE_IN_PROGRESS,"
                            + " BOT_ORDER_IN_PROGRESS, REAL_DISABLED, EXIT_GUARD_WAIT, POSITIONS_UNAVAILABLE), sem"
                            + " tradução; a tela traduz")
            String failureReason,

            // Review iteration 1, finding 2 (the route is new in this Unit, never released without it).
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    pattern = "^[0-9]+$",
                    description = "Quantidade do próprio bot planejada no pedido, em unidades base do token (texto)")
            String plannedBaseUnits) {}

    /**
     * 261201-bot-delete-discovery U1 (C1, BR1.5, BR2.8, BR5.1, BR5.3): one of the five fields of a token of the last
     * cycle, in the fixed order of the screens; KNOWN with its value as text, or UNKNOWN (never zero).
     */
    @Schema(name = "LastCycleField")
    record LastCycleFieldDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"LIQUIDITY", "VOLUME_24H", "HOLDERS", "AGE_MINUTES", "RISK_SCORE"})
            String field,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"KNOWN", "UNKNOWN"})
            String status,

            @Schema(description = "Só em KNOWN: decimal exato como texto")
            String value,

            @Schema(description = "Nome da fonte do dado, quando conhecida")
            String source,

            @Schema(format = "date-time", description = "Instante UTC do dado, quando conhecido")
            Instant observedAt) {

        static LastCycleFieldDto known(String field, String value, String source, Instant observedAt) {
            return new LastCycleFieldDto(field, "KNOWN", value, source, observedAt);
        }

        static LastCycleFieldDto unknown(String field) {
            return new LastCycleFieldDto(field, "UNKNOWN", null, null, null);
        }
    }

    @Schema(name = "LastCycleToken")
    record LastCycleTokenDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String chain,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String mint,

            String symbol,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Os cinco campos, sempre na ordem Liquidez, Volume 24 h, Holders, Idade, Risco")
            List<LastCycleFieldDto> fields) {}

    /**
     * 261201-bot-delete-discovery U1 (C1, US1.2): the filter the last cycle used and the tokens it chose. Before the
     * first cycle {@code cycleAt} and {@code outcome} are null and {@code tokens} is empty ("Ainda procurando
     * tokens."); an empty list after a cycle is "Nenhum token passou no filtro no último ciclo." (BR2.8).
     */
    @Schema(name = "LastCycleSelection")
    record LastCycleDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"DEFAULT", "CUSTOM_RULES", "TOKENS"},
                    description = "O filtro do último ciclo; antes do primeiro ciclo, o da seleção atual do bot")
            String filterKind,

            @JsonInclude(JsonInclude.Include.ALWAYS)
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    nullable = true,
                    description = "Versão do filtro padrão, só com DEFAULT depois de um ciclo")
            Integer filterVersion,

            @JsonInclude(JsonInclude.Include.ALWAYS)
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    nullable = true,
                    description = "Null antes do primeiro ciclo")
            Instant cycleAt,

            @JsonInclude(JsonInclude.Include.ALWAYS)
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    nullable = true,
                    allowableValues = {"SELECTED", "FILTER_UNAVAILABLE", "LISTING_UNAVAILABLE", "SELECTION_CHANGED"},
                    description = "SELECTED quando a seleção foi lida; os demais: o ciclo só avaliou saídas")
            String outcome,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "No máximo 10 tokens")
            List<LastCycleTokenDto> tokens) {

        static LastCycleDto of(BotQueries.LastCycleView view) {
            if (view.lastCycle().isEmpty()) {
                return new LastCycleDto(filterKind(view.bot().selection()), null, null, null, List.of());
            }
            CycleSelectionHistory.LastCycle cycle = view.lastCycle().get();
            return new LastCycleDto(
                    cycle.filterKind().name(),
                    cycle.filterVersion().orElse(null),
                    cycle.cycleAt(),
                    outcome(cycle.outcome()),
                    cycle.selected().stream()
                            .limit(TokenSelection.MAX_TOKENS)
                            .map(token -> token(token, cycle.cycleAt()))
                            .toList());
        }

        /**
         * 261201-bot-delete-discovery U3 (BR2.6, Q4): the state reaches the record, not the screen. The contract of the
         * route does not change: the block list not read is answered as {@code LISTING_UNAVAILABLE} (the cycle only
         * evaluated exits), and the screen shows only the selected tokens.
         */
        static String outcome(com.memetrade.decision.api.SelectionStatus status) {
            return switch (status) {
                case READ -> "SELECTED";
                case BLOCKLIST_UNAVAILABLE -> com.memetrade.decision.api.SelectionStatus.LISTING_UNAVAILABLE.name();
                default -> status.name();
            };
        }

        private static String filterKind(TokenSelection selection) {
            return switch (selection.kind()) {
                case DISCOVERY -> "DEFAULT";
                case CUSTOM_RULES -> "CUSTOM_RULES";
                case TOKENS -> "TOKENS";
            };
        }

        /** BR5.1: always the five fields, in the order Liquidez, Volume 24 h, Holders, Idade, Risco. */
        private static LastCycleTokenDto token(CycleSelectionHistory.LastCycleToken token, Instant cycleAt) {
            List<LastCycleFieldDto> fields = new ArrayList<>();
            fields.add(field("LIQUIDITY", token.fields().get("LIQUIDITY")));
            fields.add(field("VOLUME_24H", token.fields().get("VOLUME_24H")));
            fields.add(field("HOLDERS", token.fields().get("HOLDERS")));
            fields.add(age(token.fields().get("CREATED_AT"), cycleAt));
            fields.add(token.riskScore()
                    .map(score -> LastCycleFieldDto.known("RISK_SCORE", String.valueOf(score), null, null))
                    .orElseGet(() -> LastCycleFieldDto.unknown("RISK_SCORE")));
            return new LastCycleTokenDto(token.chain(), token.mint(), token.symbol(), fields);
        }

        private static LastCycleFieldDto field(String name, CycleSelectionHistory.ObservedField observed) {
            if (observed == null || !observed.known()) {
                return LastCycleFieldDto.unknown(name);
            }
            return LastCycleFieldDto.known(
                    name,
                    observed.value().orElseThrow().toPlainString(),
                    observed.source().orElse(null),
                    observed.observedAt().orElse(null));
        }

        /** The age in whole minutes at the cycle, from the creation time in epoch seconds (truncated, like BR2.1). */
        private static LastCycleFieldDto age(CycleSelectionHistory.ObservedField created, Instant cycleAt) {
            if (created == null || !created.known()) {
                return LastCycleFieldDto.unknown("AGE_MINUTES");
            }
            long seconds =
                    cycleAt.getEpochSecond() - created.value().orElseThrow().longValue();
            return LastCycleFieldDto.known(
                    "AGE_MINUTES",
                    String.valueOf(Math.max(0, seconds) / 60),
                    created.source().orElse(null),
                    created.observedAt().orElse(null));
        }
    }

    /** The value of a factor: KNOWN with a decimal, or UNKNOWN (never zero). */
    @Schema(name = "FactorValue")
    record FactorValueDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"KNOWN", "UNKNOWN"})
            String status,

            String value) {}

    /** C4 {@code Decision.factors[]} with the U5 additions {@code token} and {@code label}. */
    @Schema(name = "DecisionFactor")
    record FactorDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            TokenDto token,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String name,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            FactorValueDto value,

            String threshold,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            boolean satisfied,

            String label) {

        static FactorDto of(JsonNode node) {
            JsonNode value = node.get("value");
            return new FactorDto(
                    new TokenDto(
                            node.get("token").get("chain").asText(),
                            node.get("token").get("mint").asText()),
                    node.get("name").asText(),
                    new FactorValueDto(
                            value.get("status").asText(),
                            value.has("value") ? value.get("value").asText() : null),
                    node.has("threshold") ? node.get("threshold").asText() : null,
                    node.get("satisfied").asBoolean(),
                    node.has("label") ? node.get("label").asText() : null);
        }
    }

    @Schema(name = "DecisionSource")
    record SourceDto(String sourceId, String name, Boolean simulated) {}

    /** C4 {@code Decision.inputs[]}: a market value used by the decision, KNOWN or UNKNOWN, with its source. */
    @Schema(name = "DecisionInput")
    record InputDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"KNOWN", "UNKNOWN"})
            String status,

            String value,
            String reason,
            SourceDto source,
            String observedAt,
            Boolean stale) {

        static InputDto of(JsonNode node) {
            JsonNode source = node.get("source");
            return new InputDto(
                    node.get("status").asText(),
                    node.has("value") ? node.get("value").asText() : null,
                    node.has("reason") ? node.get("reason").asText() : null,
                    source == null
                            ? null
                            : new SourceDto(
                                    source.get("sourceId").asText(),
                                    source.get("name").asText(),
                                    source.get("simulated").asBoolean()),
                    node.has("observedAt") ? node.get("observedAt").asText() : null,
                    node.has("stale") ? node.get("stale").asBoolean() : null);
        }
    }

    /** C4 {@code Decision} with the U5 additions; {@code factors} and {@code inputs} as recorded. */
    @Schema(name = "Decision")
    record DecisionDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            UUID decisionId,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            UUID cycleId,

            String chain,
            String tokenMint,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"BUY", "SELL", "HOLD", "NO_TRADE"})
            String action,

            @Schema(
                    allowableValues = {
                        "UNKNOWN_DATA",
                        "STALE_DATA",
                        "INSUFFICIENT_HISTORY",
                        "ASSESSMENT_UNAVAILABLE",
                        "NO_POSITION_TO_SELL",
                        "RISK_BAND_HIGH",
                        "NO_SIGNAL",
                        "NO_TOKENS",
                        "QUANTITY_BELOW_MINIMUM"
                    })
            String noTradeReason,

            @Schema(allowableValues = {"TAKE_PROFIT", "STOP_LOSS", "MAX_HOLD", "RANGE_EXIT"})
            String exitReason,

            String requestedQuantity,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String strategyVersion,

            /**
             * 261121-paper-real-unico U1 (BR1.9, reliability-design.md "Decisão do fundador"): {@code 0} is a
             * documented sentinel that appears only in a REAL decision and means "the REAL limits of the account": a
             * REAL bot has no limits version of its own.
             */
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Versão dos limites do bot. 0 só em decisão REAL e significa \"limites da conta\":"
                            + " um bot REAL não tem versão de limites própria (BR1.9)")
            long limitsVersion,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<FactorDto> factors,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<InputDto> inputs,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String summary,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            Instant validUntil,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            Instant createdAt) {

        static DecisionDto of(StoredDecision decision) {
            List<FactorDto> factors = new ArrayList<>();
            tree(decision.factors()).forEach(node -> factors.add(FactorDto.of(node)));
            return new DecisionDto(
                    decision.decisionId(),
                    decision.cycleId(),
                    decision.chain().orElse(null),
                    decision.tokenMint().orElse(null),
                    decision.action(),
                    decision.noTradeReason().orElse(null),
                    decision.exitReason().orElse(null),
                    decision.requestedQuantity().map(q -> q.toPlainString()).orElse(null),
                    decision.strategyVersion(),
                    decision.limitsVersion(),
                    factors,
                    inputs(decision.inputs()),
                    decision.summary(),
                    decision.validUntil(),
                    decision.createdAt());
        }

        /** C4 {@code inputs}: every market value the decision used (reference prices and window buckets). */
        private static List<InputDto> inputs(String recorded) {
            List<InputDto> values = new ArrayList<>();
            for (JsonNode token : tree(recorded)) {
                if (token.has("referencePrice")) {
                    values.add(InputDto.of(token.get("referencePrice")));
                }
                for (JsonNode point : token.path("window").path("points")) {
                    values.add(InputDto.of(point.get("price")));
                    values.add(InputDto.of(point.get("volume24h")));
                }
            }
            return values;
        }

        private static JsonNode tree(String json) {
            try {
                return TREES.readTree(json);
            } catch (com.fasterxml.jackson.core.JsonProcessingException failure) {
                throw new IllegalStateException("A recorded decision could not be read", failure);
            }
        }
    }

    @Schema(name = "DecisionPage")
    record DecisionPageDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<DecisionDto> items,

            @JsonInclude(JsonInclude.Include.ALWAYS)
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true)
            String nextCursor) {}
}
