package com.memetrade.administration.web;

import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import com.memetrade.discovery.api.DefaultFilterCommands.History;
import com.memetrade.discovery.api.DefaultFilterCommands.VersionView;
import com.memetrade.discovery.api.DefaultFilterQuery.Rule;
import com.memetrade.discovery.api.DefaultFilterRefused;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import java.time.Instant;
import java.util.List;

/**
 * Shapes of the routes of the default filter in the administrative API (261201-bot-delete-discovery U5, contract C5,
 * functional-spec.md section 7). Values are exact decimals as TEXT; instants are UTC. The author of a version is never
 * read from a body: the request has no such field and an undeclared field is refused with 400.
 */
public final class DefaultFilterDtos {

    private DefaultFilterDtos() {}

    @Schema(name = "AdminDefaultFilterRule", description = "Uma regra do filtro padrão")
    public record RuleDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"LIQUIDITY", "VOLUME_24H", "HOLDERS", "AGE_MINUTES", "RISK_SCORE"})
            String field,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"GTE", "LTE"})
            String operator,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Número decimal exato em texto",
                    pattern = "^\\d+(\\.\\d+)?$")
            String value) {

        static RuleDto of(Rule rule) {
            return new RuleDto(
                    rule.field().name(),
                    rule.operator().name(),
                    rule.value().stripTrailingZeros().toPlainString());
        }
    }

    @Schema(name = "DefaultFilterVersion", description = "Uma versão imutável do filtro padrão")
    public record VersionDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1")
            int version,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "As cinco regras na ordem fixa")
            List<RuleDto> rules,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Versão dos pesos de risco de onde o limite de risco veio")
            int riskWeightSetVersion,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Id do administrador que criou; 'migration' na versão 1")
            String createdBy,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "date-time")
            Instant createdAt) {

        static VersionDto of(VersionView view) {
            return new VersionDto(
                    view.version(),
                    view.rules().stream().map(RuleDto::of).toList(),
                    view.riskWeightSetVersion(),
                    view.createdBy(),
                    view.createdAt());
        }
    }

    @Schema(name = "RiskBandLimit", description = "Pesos de risco ativos e o limite superior da faixa MÉDIA")
    public record RiskBandLimitDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int weightSetVersion,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", maximum = "100")
            int mediumMax) {}

    @Schema(name = "DefaultFilterHistory", description = "Todas as versões, da mais nova para a mais antiga")
    public record HistoryDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "A versão vigente")
            int current,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            RiskBandLimitDto riskBandLimit,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<VersionDto> versions) {

        static HistoryDto of(History history) {
            return new HistoryDto(
                    history.current(),
                    new RiskBandLimitDto(
                            history.riskLimit().weightSetVersion(),
                            history.riskLimit().mediumMax()),
                    history.versions().stream().map(VersionDto::of).toList());
        }
    }

    @Schema(
            name = "AffectedBots",
            description = "Bots com seleção por descoberta, sem os excluídos, por modo; nunca somados")
    public record AffectedBotsDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", description = "Bots simulados")
            int paper,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", description = "Bots com SOL")
            int real) {

        static AffectedBotsDto of(AffectedBots count) {
            return new AffectedBotsDto(count.paper(), count.real());
        }
    }

    @Schema(name = "DefaultFilterVersionRequest", description = "Uma versão nova a partir da vigente")
    public record VersionRequest(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "A versão que a tela mostrava como" + " vigente")
            Integer baseVersion,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Exatamente as cinco regras")
            List<RuleDto> rules,

            @Schema(description = "A contagem mostrada ao administrador; obrigatória quando a mudança afrouxa")
            AffectedBotsDto confirmedAffected) {}

    @Schema(name = "DefaultFilterViolation", description = "O problema de um campo")
    public record ViolationDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "baseVersion, rules, rules[n].field ou o nome do campo")
            String field,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"INVALID", "BELOW_MINIMUM"})
            String problem,

            @Schema(description = "O mínimo (o máximo, no risco), só em BELOW_MINIMUM")
            String minimum) {

        static ViolationDto of(DefaultFilterRefused.Violation violation) {
            return new ViolationDto(
                    violation.field(),
                    violation.problem().name(),
                    violation.minimum().orElse(null));
        }
    }

    /** RFC 7807 body of the refusals of a new version, with the extensions the screen needs. */
    @Schema(name = "DefaultFilterProblem")
    public record ProblemDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            URI type,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String title,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int status,

            String detail,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {
                        "FILTER_INVALID",
                        "FILTER_BELOW_MINIMUM",
                        "FILTER_UNCHANGED",
                        "FILTER_VERSION_CONFLICT",
                        "AFFECTED_COUNT_CHANGED"
                    })
            String code,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String correlationId,

            @Schema(description = "Os campos com problema (FILTER_INVALID e FILTER_BELOW_MINIMUM)")
            List<ViolationDto> violations,

            @Schema(description = "A versão vigente (FILTER_VERSION_CONFLICT)")
            Integer currentVersion,

            @Schema(description = "A contagem recalculada (AFFECTED_COUNT_CHANGED)")
            AffectedBotsDto affected) {}
}
