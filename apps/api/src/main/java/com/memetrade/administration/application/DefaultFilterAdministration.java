package com.memetrade.administration.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.administration.infra.FilterRefusalAudit;
import com.memetrade.bots.api.DiscoveryUsage;
import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import com.memetrade.discovery.api.DefaultFilterCommands;
import com.memetrade.discovery.api.DefaultFilterCommands.ConfirmedCount;
import com.memetrade.discovery.api.DefaultFilterCommands.Draft;
import com.memetrade.discovery.api.DefaultFilterCommands.DraftRule;
import com.memetrade.discovery.api.DefaultFilterCommands.History;
import com.memetrade.discovery.api.DefaultFilterCommands.VersionView;
import com.memetrade.discovery.api.DefaultFilterRefused;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The orchestration of the default filter by the administrator (261201-bot-delete-discovery U5; BR1.5, BR1.8, BR2.2 to
 * BR2.4, BR3.2; security-design.md SD-3, SD-4; reliability-design.md RD-2; scalability-design.md SC-3). The Discovery
 * owns the versions and their policy, the Bots owns the count of the affected bots, and this class joins them:
 *
 * <ol>
 *   <li>the creation runs in ONE transaction with the claim of the {@code Idempotency-Key} (common mechanism of the
 *       identity, operation {@code ADMIN_DEFAULT_FILTER_VERSION}, scope of the administrator): the same key and body
 *       give back the stored 201, another body {@code 409 IDEMPOTENCY_CONFLICT};
 *   <li>the Discovery reads the version in force and the ACTIVE weights and applies the policy; only when the version
 *       loosens a field it calls back here and the bots are counted again: a count that is absent or differs from the
 *       one the administrator confirmed refuses the version ({@code 409 AFFECTED_COUNT_CHANGED});
 *   <li>every refusal is an exception thrown inside the action, so the rollback takes the key with it and the same key
 *       may be used again once the problem is gone; after the rollback the refusal is audited in its own transaction.
 * </ol>
 *
 * The interval between the recount and the INSERT is an accepted risk (Q3 of the NFR Design): no lock between the bots
 * and the administration.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class DefaultFilterAdministration {

    private static final Logger log = LoggerFactory.getLogger(DefaultFilterAdministration.class);

    private final DefaultFilterCommands filters;
    private final DiscoveryUsage usage;
    private final IdempotencyGuard idempotency;
    private final TransactionTemplate transactions;
    private final FilterRefusalAudit refusals;
    private final ObjectMapper json;

    public DefaultFilterAdministration(
            DefaultFilterCommands filters,
            DiscoveryUsage usage,
            IdempotencyGuard idempotency,
            TransactionTemplate transactions,
            FilterRefusalAudit refusals,
            ObjectMapper json) {
        this.filters = filters;
        this.usage = usage;
        this.idempotency = idempotency;
        this.transactions = transactions;
        this.refusals = refusals;
        this.json = json;
    }

    /** What the administrator sent; {@code confirmed} is present only after the confirmation of a loosening. */
    public record CreateCommand(Integer baseVersion, List<DraftRule> rules, Optional<ConfirmedCount> confirmed) {}

    /** BR1.7: every version, the one in force and the ACTIVE risk limit. */
    public History history() {
        return filters.history();
    }

    /** BR2.2: the bots in discovery per mode, without the deleted ones; never summed. */
    public AffectedBots affected() {
        try {
            return usage.countUsingDefaultFilter();
        } catch (DataAccessException unreadable) {
            throw new AffectedCountUnavailable(unreadable);
        }
    }

    /**
     * Creates the next version, or gives back the stored answer of the same key and body.
     *
     * @param administrator the principal of the token, the only source of the author (SD-1)
     * @param keyHeader the raw {@code Idempotency-Key}; missing or not a UUID is {@code 400}
     * @param presenter turns the created version into the body of the 201, stored with the key
     */
    public IdempotentResponse create(
            Principal administrator, String keyHeader, CreateCommand command, Function<VersionView, Object> presenter) {
        IdempotentOperation operation = IdempotentOperation.ADMIN_DEFAULT_FILTER_VERSION;
        IdempotencyRequest call = new IdempotencyRequest(
                operation,
                IdempotencyScope.authenticated(administrator, operation),
                IdempotencyKey.parse(keyHeader),
                sha256(content(command)));
        Draft draft = new Draft(command.baseVersion(), command.rules());
        try {
            return transactions.execute(status -> idempotency.execute(call, () -> {
                VersionView created = filters.createVersion(
                        draft, administrator.userId(), current -> confirm(command.confirmed(), current));
                return IdempotentOutcome.of(IdempotentResponse.fresh(201, write(presenter.apply(created))));
            }));
        } catch (DefaultFilterRefused refused) {
            refused(administrator, refused.code().name(), refused.baseVersion(), refused.currentVersion());
            throw refused;
        } catch (AffectedCountChanged changed) {
            refused(
                    administrator,
                    "AFFECTED_COUNT_CHANGED",
                    Optional.ofNullable(command.baseVersion()),
                    changed.currentVersion());
            throw changed;
        }
    }

    /** BR2.3: the count is read again in the transaction of the creation and must equal the confirmed one. */
    private ConfirmedCount confirm(Optional<ConfirmedCount> confirmed, int currentVersion) {
        AffectedBots recount = affected();
        boolean same = confirmed.isPresent()
                && confirmed.get().paper() == recount.paper()
                && confirmed.get().real() == recount.real();
        if (!same) {
            throw new AffectedCountChanged(recount.paper(), recount.real(), currentVersion);
        }
        return new ConfirmedCount(recount.paper(), recount.real());
    }

    private void refused(Principal administrator, String code, Optional<Integer> baseVersion, int currentVersion) {
        log.info(
                "Default filter version refused: code={}, baseVersion={}, currentVersion={}",
                code,
                baseVersion.map(String::valueOf).orElse("NONE"),
                currentVersion);
        refusals.refused(administrator, code, baseVersion, currentVersion);
    }

    /** The content of the request for the digest of the key: every field, in the order it was sent. */
    static String content(CreateCommand command) {
        StringBuilder content = new StringBuilder("base=").append(command.baseVersion());
        if (command.rules() == null) {
            content.append(";rules=null");
        } else {
            for (DraftRule rule : command.rules()) {
                content.append(";rule=")
                        .append(rule == null ? "null" : rule.field() + ":" + rule.operator() + ":" + rule.value());
            }
        }
        command.confirmed()
                .ifPresentOrElse(
                        count -> content.append(";confirmed=")
                                .append(count.paper())
                                .append('/')
                                .append(count.real()),
                        () -> content.append(";confirmed=none"));
        return content.toString();
    }

    private String write(Object body) {
        try {
            return json.writeValueAsString(body);
        } catch (JsonProcessingException unwritable) {
            throw new IllegalStateException(
                    "The answer of a new default filter version could not be stored", unwritable);
        }
    }

    private static String sha256(String content) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException("SHA-256 is not available", missing);
        }
    }
}
