package com.memetrade.administration.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.administration.application.WaitlistSummaryQuery;
import com.memetrade.administration.domain.WaitlistSummaryCalculator.PeriodTotals;
import com.memetrade.administration.domain.WaitlistSummaryCalculator.Summary;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ProblemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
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
 * {@code GET /api/v1/admin/waitlist/summary} (261221-site-comercial U6; C4; BR4.1 to BR4.3; SD-6): the visits of the
 * site, the new requests and the conversion of three periods. Only the role ADMIN, never cached, no personal data.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class AdminWaitlistSummaryController {

    private final AdminAccess admins;
    private final WaitlistSummaryQuery query;

    public AdminWaitlistSummaryController(AdminAccess admins, WaitlistSummaryQuery query) {
        this.admins = admins;
        this.query = query;
    }

    @Operation(
            operationId = "getWaitlistSummary",
            summary = "Visitas, pedidos novos e conversão de hoje, 7 e 28 dias, em dias UTC",
            security = @SecurityRequirement(name = "accessToken"))
    @ApiResponse(responseCode = "200", description = "Os três períodos, com hoje; só números, sem dado pessoal")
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
    @ApiResponse(
            responseCode = "503",
            description = "SERVICE_UNAVAILABLE quando um dos dois totais não pode ser lido; nunca sai zero no lugar",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping("/api/v1/admin/waitlist/summary")
    public ResponseEntity<WaitlistSummaryDto> summary(@Parameter(hidden = true) HttpServletRequest request) {
        admins.requireAdministrator(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(WaitlistSummaryDto.of(query.summary()));
    }

    @Schema(name = "WaitlistSummary", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    public record WaitlistSummaryDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "date-time")
            Instant asOf,

            @ArraySchema(minItems = 3, maxItems = 3, arraySchema = @Schema(requiredMode = Schema.RequiredMode.REQUIRED))
            List<SummaryPeriodDto> periods) {

        static WaitlistSummaryDto of(Summary summary) {
            return new WaitlistSummaryDto(
                    summary.asOf(),
                    summary.periods().stream().map(SummaryPeriodDto::of).toList());
        }
    }

    /** Every field always leaves, the conversion included: the general rule of the API would omit the null (SD-6). */
    @Schema(name = "SummaryPeriod", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record SummaryPeriodDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"TODAY", "LAST_7_DAYS", "LAST_28_DAYS"})
            String period,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0")
            long visits,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0")
            long requests,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    types = {"string", "null"},
                    description = "Pedidos ÷ visitas em decimal exato, cortado na 4.ª casa, como texto (por exemplo"
                            + " \"0.0425\"); null quando visits = 0 (a tela mostra \"sem dados\"); pode passar de 1")
            String conversion) {

        static SummaryPeriodDto of(PeriodTotals totals) {
            return new SummaryPeriodDto(
                    totals.period().name(),
                    totals.visits(),
                    totals.requests(),
                    totals.conversion().map(BigDecimal::toPlainString).orElse(null));
        }
    }
}
