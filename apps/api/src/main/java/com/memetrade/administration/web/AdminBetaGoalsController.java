package com.memetrade.administration.web;

import com.memetrade.administration.application.BetaGoalsQuery;
import com.memetrade.administration.domain.BetaGoalsCalculator.GuestRow;
import com.memetrade.administration.domain.BetaGoalsCalculator.Indicator;
import com.memetrade.administration.domain.BetaGoalsCalculator.Report;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ProblemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /api/v1/admin/beta-goals} (261201-bot-delete-discovery U5; contract C5; F6; BR1.1, BR4.1 to BR4.6;
 * security-design.md SD-1, SD-5): the three goals of the beta, the note about deleted bots and one row per guest by its
 * short account identifier only, never a wallet, a name nor a value. Only the role ADMIN; instants in UTC and shares as
 * exact decimals in text. Read only, never cached.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class AdminBetaGoalsController {

    /** BR4.6: the fixed note the screen shows; a code, so the text stays in the screen's language. */
    static final String NOTE = "DELETED_BOTS_COUNT_ERASED_DRAFTS_DO_NOT";

    private final AdminAccess admins;
    private final BetaGoalsQuery goals;

    public AdminBetaGoalsController(AdminAccess admins, BetaGoalsQuery goals) {
        this.admins = admins;
        this.goals = goals;
    }

    @Operation(
            operationId = "getBetaGoals",
            summary = "Metas do beta: bots em descoberta, primeiro bot em 5 minutos e primeira ordem em 24 horas"
                    + " (BR4.1 a BR4.6)",
            security = @SecurityRequirement(name = "accessToken"))
    @ApiResponse(responseCode = "200", description = "Indicadores e linhas por convidado, sem dado pessoal")
    @ApiResponse(
            responseCode = "401",
            description = "UNAUTHENTICATED",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "FORBIDDEN_ROLE para token de convidado, auditado como REQUEST_FORBIDDEN",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping("/api/v1/admin/beta-goals")
    public ResponseEntity<BetaGoalsReportDto> betaGoals(@Parameter(hidden = true) HttpServletRequest request) {
        admins.requireAdministrator(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(BetaGoalsReportDto.of(goals.report()));
    }

    @Schema(name = "GoalIndicator", description = "Um indicador de meta, com numerador e denominador")
    public record GoalIndicatorDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0")
            int numerator,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0")
            int denominator,

            @Schema(
                    description = "Parcela em decimal exato com 4 casas; ausente com denominador zero",
                    pattern = "^\\d+\\.\\d{4}$")
            String share,

            @Schema(description = "Limite da meta; só na parcela em descoberta", pattern = "^\\d+(\\.\\d+)?$")
            String threshold,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"MET", "NOT_MET", "NO_DATA", "NO_THRESHOLD"})
            String status,

            @Schema(description = "Só na primeira ordem: bots ainda dentro das 24 horas", minimum = "0")
            Integer pending) {

        static GoalIndicatorDto of(Indicator indicator) {
            return new GoalIndicatorDto(
                    indicator.numerator(),
                    indicator.denominator(),
                    indicator.share().map(BigDecimal::toPlainString).orElse(null),
                    indicator.threshold().map(BigDecimal::toPlainString).orElse(null),
                    indicator.status().name(),
                    indicator.pending().orElse(null));
        }
    }

    @Schema(name = "GuestGoalRow", description = "Um convidado, só pelo identificador curto da conta")
    public record GuestGoalRowDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "8 primeiros caracteres da conta",
                    minLength = 8,
                    maxLength = 8)
            String accountRef,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "date-time")
            Instant firstLoginAt,

            @Schema(format = "date-time") Instant firstBotAt,

            @Schema(minimum = "0", description = "Minutos inteiros, truncados")
            Long minutesToFirstBot,

            @Schema(allowableValues = {"DISCOVERY", "CUSTOM_RULES", "TOKENS"})
            String firstBotSelectionKind,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"YES", "NO", "PENDING", "NOT_APPLICABLE"})
            String firstDiscoveryBotTradedWithin24h) {

        static GuestGoalRowDto of(GuestRow row) {
            return new GuestGoalRowDto(
                    row.accountRef(),
                    row.firstLoginAt(),
                    row.firstBotAt().orElse(null),
                    row.minutesToFirstBot().orElse(null),
                    row.firstBotSelectionKind().map(Enum::name).orElse(null),
                    row.firstDiscoveryBotTradedWithin24h().name());
        }
    }

    @Schema(name = "BetaGoalsReport", description = "Metas do beta calculadas agora; nada é guardado")
    public record BetaGoalsReportDto(
            @Schema(format = "date-time", description = "Primeiro login do primeiro convidado")
            Instant windowStart,

            @Schema(format = "date-time", description = "windowStart + 30 dias")
            Instant windowEnd,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            GoalIndicatorDto discoveryShare,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            GoalIndicatorDto firstBotWithinFiveMinutes,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            GoalIndicatorDto firstOrderWithin24h,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<GuestGoalRowDto> guests,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {NOTE},
                    description = "Nota fixa: bots excluídos contam; rascunhos apagados de verdade não")
            String note,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "date-time")
            Instant computedAt) {

        static BetaGoalsReportDto of(Report report) {
            return new BetaGoalsReportDto(
                    report.window().map(window -> window.start()).orElse(null),
                    report.window().map(window -> window.end()).orElse(null),
                    GoalIndicatorDto.of(report.discoveryShare()),
                    GoalIndicatorDto.of(report.firstBotWithinFiveMinutes()),
                    GoalIndicatorDto.of(report.firstOrderWithin24h()),
                    report.guests().stream().map(GuestGoalRowDto::of).toList(),
                    NOTE,
                    report.computedAt());
        }
    }
}
