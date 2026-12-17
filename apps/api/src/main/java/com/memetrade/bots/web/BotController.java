package com.memetrade.bots.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.application.BotCommandService;
import com.memetrade.bots.application.BotNotFoundException;
import com.memetrade.bots.application.BotQueries;
import com.memetrade.bots.application.BotSummaryView;
import com.memetrade.bots.application.DraftInput;
import com.memetrade.bots.application.RealEligibilityReader;
import com.memetrade.bots.domain.StrategyTemplates;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.QueryParameters;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The routes of C4 (U5): templates, the bots of the person, the wizard, the lifecycle commands, the limits and the
 * decisions. Tenant and person come only from the token (BR2.10): another person's bot is 404. Every state change
 * takes an {@code Idempotency-Key} through the common mechanism (the filter of U1 already refused a missing one) and
 * answers the confirmed state of the server. No route transfers balance nor changes the mode: a {@code mode} other
 * than PAPER is refused with 403 by the common filter (BR2.9).
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class BotController {

    static final int DEFAULT_LIMIT = 50;
    static final int MAX_LIMIT = 100;
    private static final Set<String> COMMANDS = Set.of("start", "pause", "resume", "stop");

    private final BotCommandService commands;
    private final BotQueries queries;
    private final AuthContext auth;
    private final ObjectMapper json;
    private final Clock clock;
    private final RealEligibilityReader eligibility;
    private final com.memetrade.bots.api.OwnQuantitySell ownQuantity;
    private com.memetrade.bots.application.BotDeletionService deletions;
    private DeletionNotFound notFound;

    /** 261201-bot-delete-discovery U2 (C2, SD-2): the deletion, its undo and the path of their 404. */
    @org.springframework.beans.factory.annotation.Autowired
    void useDeletion(com.memetrade.bots.application.BotDeletionService deletions, DeletionNotFound notFound) {
        this.deletions = deletions;
        this.notFound = notFound;
    }

    private com.memetrade.bots.application.PositionCloseService closes;

    /** 261201-bot-delete-discovery U4 (C4, SD-1): the close request of the REAL positions of a stopped bot. */
    @org.springframework.beans.factory.annotation.Autowired
    void useCloseRequests(com.memetrade.bots.application.PositionCloseService closes) {
        this.closes = closes;
    }

    @Operation(
            operationId = "requestPositionClose",
            summary = "Pede o encerramento das posições REAL de um bot parado: uma venda por token, só do próprio bot"
                    + " (261201-bot-delete-discovery U4, C4, BR1)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters =
                    @Parameter(
                            name = IdempotencyKey.HEADER,
                            in = ParameterIn.HEADER,
                            required = true,
                            schema = @Schema(type = "string", format = "uuid")),
            responses = {
                @ApiResponse(
                        responseCode = "202",
                        description = "O pedido, com cada posição em CLOSING e a versão nova do bot",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = BotDtos.CloseRequestDto.class))),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa, de outra conta, excluído ou inexistente",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "409",
                        description = "BOT_STATE_FORBIDS_CLOSE (bot PAPER ou fora de STOPPED); REAL_DISABLED (o REAL"
                                + " ou o encerramento desligado: use o saque); CLOSE_REQUEST_ALREADY_OPEN;"
                                + " ORDER_IN_PROGRESS (ordem em andamento ou posição em venda); NO_OPEN_POSITIONS"
                                + " (CloseRequestRefusedProblem; em CLOSE_REQUEST_ALREADY_OPEN, requestId é o pedido"
                                + " aberto); BOT_CONFLICT; IDEMPOTENCY_CONFLICT (Problem)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = BotDtos.CloseRefusedProblemDto.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "POSITIONS_UNAVAILABLE: as posições do bot não puderam ser lidas; nada foi"
                                + " gravado; tentar de novo",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @PostMapping("/api/v1/bots/{botId}/position-close-requests")
    public ResponseEntity<BotDtos.CloseRequestDto> requestPositionClose(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        IdempotentResponse response;
        try {
            response = closes.request(person, bot, key(request));
        } catch (BotNotFoundException missing) {
            throw notFound.refuse(
                    person, bot, com.memetrade.bots.infra.BotRefusalAuditExecutor.NotFoundPath.BOT_CLOSE_REQUEST);
        }
        try {
            return ResponseEntity.status(response.status())
                    .cacheControl(CacheControl.noStore())
                    .body(json.readValue(response.body(), BotDtos.CloseRequestDto.class));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A stored close request answer could not be read", failure);
        }
    }

    @Operation(
            operationId = "previewPositionClose",
            summary =
                    "Posições REAL abertas de um bot parado com a quantidade do próprio bot disponível agora, antes do"
                            + " pedido de encerramento (261201-bot-delete-discovery U4, F6 item 1, BR5.2)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "As posições abertas, na ordem do mint; nada é gravado",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = BotDtos.CloseRequestPreviewDto.class))),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa, de outra conta, excluído ou inexistente",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "409",
                        description = "BOT_STATE_FORBIDS_CLOSE (bot PAPER ou fora de STOPPED); REAL_DISABLED (o REAL"
                                + " ou o encerramento desligado: use o saque)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = BotDtos.CloseRefusedProblemDto.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "POSITIONS_UNAVAILABLE: as posições do bot não puderam ser lidas; tentar de novo",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots/{botId}/position-close-requests/preview")
    public ResponseEntity<BotDtos.CloseRequestPreviewDto> previewPositionClose(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        List<com.memetrade.bots.application.PositionCloseService.PreviewPosition> positions;
        try {
            positions = closes.preview(person, bot);
        } catch (BotNotFoundException missing) {
            throw notFound.refuse(
                    person, bot, com.memetrade.bots.infra.BotRefusalAuditExecutor.NotFoundPath.BOT_CLOSE_REQUEST);
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new BotDtos.CloseRequestPreviewDto(positions.stream()
                        .map(position -> new BotDtos.CloseRequestPreviewPositionDto(
                                position.mint(), Long.toString(position.availableBaseUnits())))
                        .toList()));
    }

    @Operation(
            operationId = "getPositionCloseRequest",
            summary = "Situação do pedido de encerramento, calculada das ordens (261201-bot-delete-discovery U4, F3)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(responseCode = "200", description = "O pedido com a situação de cada posição"),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: pedido de outra conta, de outro bot ou inexistente",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots/{botId}/position-close-requests/{requestId}")
    public ResponseEntity<BotDtos.CloseRequestDto> getPositionCloseRequest(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("requestId")
                    String requestId) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        UUID closeRequest = QueryParameters.requireUuid("requestId", requestId);
        com.memetrade.bots.application.CloseRequestView view;
        try {
            view = closes.status(person, bot, closeRequest);
        } catch (BotNotFoundException missing) {
            throw notFound.refuse(
                    person, bot, com.memetrade.bots.infra.BotRefusalAuditExecutor.NotFoundPath.BOT_CLOSE_REQUEST);
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new BotDtos.CloseRequestDto(
                        view.requestId(),
                        view.status(),
                        view.positions().stream()
                                .map(position -> new BotDtos.CloseRequestPositionDto(
                                        position.mint(),
                                        position.status(),
                                        position.failureReason(),
                                        position.plannedBaseUnits()))
                                .toList(),
                        view.botVersion()));
    }

    public BotController(
            BotCommandService commands,
            BotQueries queries,
            AuthContext auth,
            ObjectMapper json,
            Clock clock,
            RealEligibilityReader eligibility,
            com.memetrade.bots.api.OwnQuantitySell ownQuantity) {
        this.commands = commands;
        this.queries = queries;
        this.auth = auth;
        this.json = json;
        this.clock = clock;
        this.eligibility = eligibility;
        this.ownQuantity = ownQuantity;
    }

    @Operation(
            operationId = "listStrategyTemplates",
            summary = "Estratégias modelo com parâmetros, padrões e faixas (FR7.1)",
            security = @SecurityRequirement(name = "accessToken"))
    @GetMapping("/api/v1/strategy-templates")
    public List<BotDtos.TemplateDto> templates() {
        auth.current();
        return StrategyTemplates.ALL.stream().map(BotDtos.TemplateDto::of).toList();
    }

    @Operation(
            operationId = "listBots",
            summary = "Bots da pessoa por estado, inclusive rascunhos, com o contador de ativos (FR7.7)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Página dos bots; cada item traz lastOrder (campo novo, opcional para o"
                                + " consumidor)"),
                @ApiResponse(
                        responseCode = "400",
                        description = "VALIDATION_FAILED",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots")
    public BotDtos.BotPageDto list(
            @Parameter(schema = @Schema(implementation = BotState.class)) @RequestParam(required = false) String state,
            @Parameter(
                            description = "261121-paper-real-unico U3 (BR1.2): só os bots deste modo; ausente, os dois",
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"PAPER", "REAL"}))
                    @RequestParam(required = false)
                    String market,
            @Parameter(schema = @Schema(type = "string")) @RequestParam(required = false) String cursor,
            @Parameter(schema = @Schema(type = "integer", minimum = "1", maximum = "100", defaultValue = "50"))
                    @RequestParam(required = false)
                    String limit,
            @Parameter(hidden = true) @RequestParam MultiValueMap<String, String> parameters) {
        Principal person = auth.current();
        QueryParameters query = QueryParameters.of(parameters, Set.of("state", "market", "cursor", "limit"));
        int size = query.integer("limit", DEFAULT_LIMIT, 1, MAX_LIMIT);
        Optional<BotState> filter = query.text("state").flatMap(text -> parseState(text, query));
        Optional<String> marketFilter = query.text("market").flatMap(text -> parseMarket(text, query));
        query.validate();
        BotQueries.BotList page = queries.list(person, filter, marketFilter, query.text("cursor"), size);
        return new BotDtos.BotPageDto(
                // 261216-web-canvas-fidelity U2 (C1, BR2.4): only this route fills lastOrder.
                page.page().items().stream()
                        .map(bot ->
                                BotSummaryView.of(bot, clock.instant()).withLastOrder(page.lastOrderOf(bot.botId())))
                        .toList(),
                page.page().next().orElse(null),
                page.activeCount(),
                com.memetrade.bots.domain.BotStateMachine.ACTIVE_LIMIT,
                page.matchingCount(),
                page.totalCount(),
                ownQuantity.enabled());
    }

    /** 261121-paper-real-unico U3 (BR1.2): only PAPER or REAL; anything else is a violation of {@code market}. */
    private static Optional<String> parseMarket(String text, QueryParameters query) {
        if ("PAPER".equals(text) || "REAL".equals(text)) {
            return Optional.of(text);
        }
        query.violation("market", "Must be PAPER or REAL.");
        return Optional.empty();
    }

    @Operation(
            operationId = "createBot",
            summary = "Cria o rascunho (DRAFT) no modo escolhido (market), a partir de uma estratégia modelo (BR1.1)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters =
                    @Parameter(
                            name = IdempotencyKey.HEADER,
                            in = ParameterIn.HEADER,
                            required = true,
                            schema = @Schema(type = "string", format = "uuid")),
            responses = {
                @ApiResponse(responseCode = "201", description = "Rascunho criado no modo escolhido"),
                @ApiResponse(
                        responseCode = "409",
                        description = "REAL_NOT_ELIGIBLE: market = REAL e a pessoa não pode criar bot REAL; reason traz"
                                + " o motivo mais forte (KILL_SWITCH, REAL_DISABLED, WALLET_INACTIVE, NOT_RELEASED ou"
                                + " QUARANTINE). Também IDEMPOTENCY_CONFLICT, como hoje",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "422",
                        description = "VALIDATION_FAILED: nome, templateId ou market inválido",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "SERVICE_UNAVAILABLE: a elegibilidade do REAL não pôde ser lida; falha fechada,"
                                + " nenhum bot é criado",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @PostMapping("/api/v1/bots")
    public ResponseEntity<BotSummaryView> create(
            @RequestBody BotDtos.CreateBotRequest body, @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        return answer(commands.create(person, body.templateId(), body.name(), body.market(), key(request)));
    }

    @Operation(
            operationId = "getRealEligibility",
            summary = "Se a pessoa pode criar um bot REAL agora, com o motivo mais forte quando não pode (FR1.2,"
                    + " ADR-005)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(responseCode = "200", description = "A elegibilidade"),
                @ApiResponse(
                        responseCode = "503",
                        description = "SERVICE_UNAVAILABLE: o estado do REAL não pôde ser lido; a tela mantém Real"
                                + " desabilitada (falha fechada)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots/real-eligibility")
    public ResponseEntity<BotDtos.RealEligibilityDto> realEligibility() {
        Principal person = auth.current();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(BotDtos.RealEligibilityDto.of(eligibility.forRead(person)));
    }

    @Operation(
            operationId = "getBot",
            summary = "Um bot da pessoa com o rascunho e os limites vigentes (AC4.4.1, BR6.2)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(responseCode = "200", description = "O bot"),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots/{botId}")
    public BotDtos.BotDetailDto get(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId) {
        Principal person = auth.current();
        return BotDtos.BotDetailDto.of(
                queries.get(person, QueryParameters.requireUuid("botId", botId)), clock.instant());
    }

    @Operation(
            operationId = "saveBotDraft",
            summary = "Salva a etapa do assistente (AC4.1.3)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters =
                    @Parameter(
                            name = IdempotencyKey.HEADER,
                            in = ParameterIn.HEADER,
                            required = true,
                            schema = @Schema(type = "string", format = "uuid")),
            responses = {
                @ApiResponse(responseCode = "200", description = "Etapa salva"),
                @ApiResponse(
                        responseCode = "413",
                        description = "PAYLOAD_TOO_LARGE: corpo acima de 16 KB (261201-bot-delete-discovery U1)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "422",
                        description =
                                "LIMIT_INCOHERENT, VIRTUAL_BALANCE_ABOVE_CAP, VALIDATION_FAILED, BOT_SELECTION_INVALID"
                                        + " (seleção mal formada) ou REAL_DISCOVERY_ACCEPTANCE_REQUIRED (etapa 3 de um"
                                        + " rascunho do modo real com descoberta automática sem realDiscoveryAccepted"
                                        + " true; 261201-bot-delete-discovery U3)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @PutMapping("/api/v1/bots/{botId}/draft")
    public ResponseEntity<BotSummaryView> saveDraft(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @RequestBody BotDtos.DraftRequest body,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        if (body.step() == null || body.step() < 1 || body.step() > 4) {
            throw ApiException.validation("step", "A etapa vai de 1 a 4.");
        }
        DraftInput input = new DraftInput(
                body.step(),
                body.parameters(),
                body.tokenSelection() == null ? null : body.tokenSelection().raw(),
                body.limits() == null ? null : body.limits().raw(),
                body.virtualBalance(),
                body.realDiscoveryAccepted());
        return answer(commands.saveDraft(person, bot, input, key(request)));
    }

    @Operation(
            operationId = "runBotCommand",
            summary = "Comandos de ciclo de vida: start, pause, resume e stop (BR2.2 a BR2.7)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters =
                    @Parameter(
                            name = IdempotencyKey.HEADER,
                            in = ParameterIn.HEADER,
                            required = true,
                            schema = @Schema(type = "string", format = "uuid")),
            responses = {
                @ApiResponse(responseCode = "200", description = "Estado confirmado"),
                @ApiResponse(
                        responseCode = "409",
                        description = "INVALID_TRANSITION, ACTIVE_BOT_LIMIT, PAUSED_BY_SYSTEM ou"
                                + " DAILY_LOSS_LIMIT_REACHED",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "422",
                        description = "REAL_DISCOVERY_ACCEPTANCE_REQUIRED: start ou resume de um bot do modo real com"
                                + " descoberta automática sem nenhum aceite gravado (261201-bot-delete-discovery U3)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "SERVICE_UNAVAILABLE: tentar de novo",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @PostMapping("/api/v1/bots/{botId}/commands/{command}")
    public ResponseEntity<BotSummaryView> command(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @Parameter(
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"start", "pause", "resume", "stop"}))
                    @PathVariable("command")
                    String command,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        String name = command.toLowerCase(Locale.ROOT);
        if (!COMMANDS.contains(name)) {
            throw ApiException.validation("command", "Use start, pause, resume ou stop.");
        }
        IdempotencyKey key = key(request);
        IdempotentResponse response =
                switch (name) {
                    case "start" -> commands.start(person, bot, key);
                    case "pause" -> commands.pause(person, bot, key);
                    case "resume" -> commands.resume(person, bot, key);
                    default -> commands.stop(person, bot, key);
                };
        return answer(response);
    }

    @Operation(
            operationId = "changeBotLimits",
            summary = "Nova versão dos limites, válida só para operações futuras (US4.9)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters =
                    @Parameter(
                            name = IdempotencyKey.HEADER,
                            in = ParameterIn.HEADER,
                            required = true,
                            schema = @Schema(type = "string", format = "uuid")),
            responses = {
                @ApiResponse(responseCode = "201", description = "Nova versão gravada"),
                @ApiResponse(
                        responseCode = "422",
                        description = "LIMIT_INCOHERENT, ou VALIDATION_FAILED no campo limits num bot REAL: um bot REAL"
                                + " usa os limites REAL da conta e não tem limites próprios (BR1.9)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @PostMapping("/api/v1/bots/{botId}/limits")
    public ResponseEntity<BotSummaryView> limits(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @RequestBody BotDtos.LimitsDto body,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        return answer(commands.changeLimits(person, bot, body.raw(), key(request)));
    }

    @Operation(
            operationId = "changeBotSelection",
            summary = "Edita a seleção de tokens fora do rascunho: descoberta automática, filtros próprios ou tokens"
                    + " (261201-bot-delete-discovery U1, BR4.1 a BR4.3)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters = {
                @Parameter(
                        name = IdempotencyKey.HEADER,
                        in = ParameterIn.HEADER,
                        required = true,
                        schema = @Schema(type = "string", format = "uuid")),
                @Parameter(
                        name = "If-Match",
                        in = ParameterIn.HEADER,
                        required = false,
                        description = "Versão do bot vista pela tela (BotDetail.version); ausente, vale a versão atual",
                        schema = @Schema(type = "string", pattern = "^\"?\\d{1,18}\"?$"))
            },
            responses = {
                @ApiResponse(responseCode = "200", description = "Seleção gravada; o estado do bot não muda"),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa ou inexistente",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "409",
                        description = "BOT_STATE_FORBIDS_EDIT: bot ACTIVE, CLOSING_PENDING ou rascunho (use o"
                                + " assistente); BOT_CONFLICT: a versão do bot mudou; IDEMPOTENCY_CONFLICT, como hoje",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "413",
                        description = "PAYLOAD_TOO_LARGE: corpo acima de 16 KB",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "422",
                        description = "BOT_SELECTION_INVALID: seleção mal formada ou campo não aceito (inclusive"
                                + " tenantId), os campos dizem qual; REAL_DISCOVERY_ACCEPTANCE_REQUIRED: bot do modo real"
                                + " com DISCOVERY sem realDiscoveryAccepted true (261201-bot-delete-discovery U3)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @PutMapping("/api/v1/bots/{botId}/selection")
    public ResponseEntity<BotSummaryView> changeSelection(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @RequestBody BotDtos.SelectionDto body,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        Optional<Long> expected = expectedVersion(request.getHeader("If-Match"));
        return answer(commands.changeSelection(person, bot, body.raw(), expected, key(request)));
    }

    @Operation(
            operationId = "deleteBot",
            summary = "Exclui o bot: marca (com desfazer) ou apaga de verdade só o rascunho sem limites e sem ordem"
                    + " (261201-bot-delete-discovery U2, FR6, BR1 a BR2)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters = {
                @Parameter(
                        name = IdempotencyKey.HEADER,
                        in = ParameterIn.HEADER,
                        required = true,
                        schema = @Schema(type = "string", format = "uuid")),
                @Parameter(
                        name = "If-Match",
                        in = ParameterIn.HEADER,
                        required = false,
                        description = "Versão do bot vista pela tela (BotDetail.version); ausente, vale a versão atual",
                        schema = @Schema(type = "string", pattern = "^\"?\\d{1,18}\"?$"))
            },
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "MARKED com o prazo do desfazer, ou HARD_DELETED sem prazo",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema =
                                                @Schema(
                                                        implementation =
                                                                com.memetrade.bots.application.DeletionResultView
                                                                        .class))),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa, de outra conta ou inexistente (o mesmo corpo)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "409",
                        description = "BOT_DELETE_NOT_ALLOWED (estado, posição aberta e, no bot REAL, CLOSE_PENDING ou"
                                + " ORDER_IN_PROGRESS), com reason, state e openPositions; REAL_DELETE_NOT_AVAILABLE"
                                + " não é mais devolvido (U4); BOT_CONFLICT (o bot está ocupado ou mudou) e"
                                + " IDEMPOTENCY_CONFLICT, como Problem",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = BotDtos.DeletionRefusedProblemDto.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "SERVICE_UNAVAILABLE: as posições PAPER não puderam ser lidas;"
                                + " POSITIONS_UNAVAILABLE: as posições do bot REAL não puderam ser lidas; tentar de"
                                + " novo",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @DeleteMapping("/api/v1/bots/{botId}")
    public ResponseEntity<com.memetrade.bots.application.DeletionResultView> delete(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        Optional<Long> expected = expectedVersion(request.getHeader("If-Match"));
        IdempotentResponse response;
        try {
            response = deletions.delete(person, bot, expected, key(request));
        } catch (BotNotFoundException missing) {
            throw notFound.refuse(
                    person, bot, com.memetrade.bots.infra.BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
        }
        try {
            return ResponseEntity.status(response.status())
                    .cacheControl(CacheControl.noStore())
                    .body(json.readValue(response.body(), com.memetrade.bots.application.DeletionResultView.class));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A stored deletion answer could not be read", failure);
        }
    }

    @Operation(
            operationId = "undoBotDeletion",
            summary = "Desfaz a exclusão dentro da janela de 15 s do servidor (261201-bot-delete-discovery U2, FR7)",
            security = @SecurityRequirement(name = "accessToken"),
            parameters =
                    @Parameter(
                            name = IdempotencyKey.HEADER,
                            in = ParameterIn.HEADER,
                            required = true,
                            schema = @Schema(type = "string", format = "uuid")),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "O bot como estava; sem efeito quando o bot não está excluído"),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa, de outra conta ou inexistente (o mesmo corpo)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "409",
                        description = "UNDO_WINDOW_EXPIRED: o prazo passou e o bot fica excluído; BOT_CONFLICT;"
                                + " IDEMPOTENCY_CONFLICT",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @PostMapping("/api/v1/bots/{botId}/deletion/undo")
    public ResponseEntity<BotSummaryView> undoDeletion(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        try {
            return answer(deletions.undo(person, bot, key(request)));
        } catch (BotNotFoundException missing) {
            throw notFound.refuse(person, bot, com.memetrade.bots.infra.BotRefusalAuditExecutor.NotFoundPath.BOT_UNDO);
        }
    }

    @Operation(
            operationId = "getBotLastCycleSelection",
            summary = "Filtro usado e tokens escolhidos no último ciclo do bot (261201-bot-delete-discovery U1, US1.2)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(responseCode = "200", description = "O último ciclo, ou nenhum ainda"),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa ou inexistente",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots/{botId}/selection/last-cycle")
    public ResponseEntity<BotDtos.LastCycleDto> lastCycle(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(BotDtos.LastCycleDto.of(queries.lastCycle(person, bot)));
    }

    /** BR4.3: the version the screen saw, as a number with or without the quotes of an entity tag. */
    static Optional<Long> expectedVersion(String header) {
        if (header == null || header.isBlank()) {
            return Optional.empty();
        }
        String text = header.trim();
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            text = text.substring(1, text.length() - 1);
        }
        if (!text.matches("\\d{1,18}")) {
            throw ApiException.validation("If-Match", "Informe a versão do bot.");
        }
        return Optional.of(Long.parseLong(text));
    }

    @Operation(
            operationId = "listBotDecisions",
            summary = "Decisões explicadas do bot, mais novas primeiro (US4.5)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(responseCode = "200", description = "Página das decisões"),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra pessoa",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots/{botId}/decisions")
    public BotDtos.DecisionPageDto decisions(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId,
            @Parameter(schema = @Schema(type = "string")) @RequestParam(required = false) String cursor,
            @Parameter(schema = @Schema(type = "integer", minimum = "1", maximum = "100", defaultValue = "50"))
                    @RequestParam(required = false)
                    String limit,
            @Parameter(hidden = true) @RequestParam MultiValueMap<String, String> parameters) {
        Principal person = auth.current();
        UUID bot = QueryParameters.requireUuid("botId", botId);
        QueryParameters query = QueryParameters.of(parameters, Set.of("cursor", "limit"));
        int size = query.integer("limit", DEFAULT_LIMIT, 1, MAX_LIMIT);
        query.validate();
        var page = queries.decisions(person, bot, query.text("cursor"), size);
        return new BotDtos.DecisionPageDto(
                page.items().stream().map(BotDtos.DecisionDto::of).toList(),
                page.next().orElse(null));
    }

    // ----- helpers -----

    private static Optional<BotState> parseState(String text, QueryParameters query) {
        try {
            return Optional.of(BotState.valueOf(text));
        } catch (IllegalArgumentException unknown) {
            query.violation("state", "Estado desconhecido.");
            return Optional.empty();
        }
    }

    /** The common Idempotency-Key filter already refused a missing or malformed key with 400. */
    private static IdempotencyKey key(HttpServletRequest request) {
        return IdempotencyKey.parse(request.getHeader(IdempotencyKey.HEADER));
    }

    private ResponseEntity<BotSummaryView> answer(IdempotentResponse response) {
        try {
            return ResponseEntity.status(response.status())
                    .cacheControl(CacheControl.noStore())
                    .body(json.readValue(response.body(), BotSummaryView.class));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A stored bot answer could not be read", failure);
        }
    }
}
