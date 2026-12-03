package com.memetrade.discovery.infra;

import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.shared.config.ProcessRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /api/v1/discovery/default-filter} (261201-bot-delete-discovery U1, C1, BR1.5, BR5.1, security-design.md
 * SD-1): the default filter in force, its version and its five rules in the fixed order of the screens. Needs a session
 * (401 without one); it is not data of a client, so it has no tenant.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class DefaultFilterController {

    private final DefaultFilterQuery filters;
    private final AuthContext auth;

    public DefaultFilterController(DefaultFilterQuery filters, AuthContext auth) {
        this.filters = filters;
        this.auth = auth;
    }

    @Operation(
            operationId = "getDefaultFilter",
            summary = "Filtro padrão vigente da descoberta automática, com a versão e as cinco regras",
            security = @SecurityRequirement(name = "accessToken"))
    @GetMapping("/api/v1/discovery/default-filter")
    public DefaultFilterDto current() {
        auth.current();
        return DefaultFilterDto.of(filters.current());
    }

    @Schema(name = "DefaultFilter")
    public record DefaultFilterDto(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int version,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int riskWeightSetVersion,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<RuleDto> rules) {

        static DefaultFilterDto of(DefaultFilterQuery.DefaultFilter filter) {
            return new DefaultFilterDto(
                    filter.version(),
                    filter.riskWeightSetVersion(),
                    filter.rules().stream()
                            .map(rule -> new RuleDto(
                                    rule.field().name(),
                                    rule.operator().name(),
                                    rule.value().stripTrailingZeros().toPlainString()))
                            .toList());
        }
    }

    @Schema(name = "DefaultFilterRule")
    public record RuleDto(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"LIQUIDITY", "VOLUME_24H", "HOLDERS", "AGE_MINUTES", "RISK_SCORE"})
            String field,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"GTE", "LTE"})
            String operator,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^\\d+(\\.\\d+)?$")
            String value) {}
}
