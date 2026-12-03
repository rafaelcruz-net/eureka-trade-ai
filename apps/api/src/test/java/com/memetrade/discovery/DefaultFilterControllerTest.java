package com.memetrade.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.discovery.domain.DefaultFilterVersion;
import com.memetrade.discovery.infra.DefaultFilterController;
import com.memetrade.discovery.infra.DefaultFilterController.DefaultFilterDto;
import com.memetrade.discovery.infra.DefaultFilterController.RuleDto;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.api.UnauthenticatedException;
import com.memetrade.shared.error.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Step 13 of 261201-bot-delete-discovery U1 (US1.1, US1.2; BR1.5, BR3.1, BR5.1; SD-1): the route of the default filter
 * needs a session (401 without it, before any read) and answers the version and the five rules in the fixed order.
 */
class DefaultFilterControllerTest {

    private static final Principal PERSON = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);

    private final AtomicInteger reads = new AtomicInteger();

    @Test
    void withoutASessionTheAnswerIs401AndNothingIsRead() {
        DefaultFilterController controller = new DefaultFilterController(query(), session(Optional.empty()));

        assertThatThrownBy(controller::current)
                .isInstanceOf(UnauthenticatedException.class)
                .satisfies(failure ->
                        assertThat(((ApiException) failure).code().status()).isEqualTo(401));
        assertThat(reads).hasValue(0);
    }

    @Test
    void withASessionTheFiveRulesComeInTheFixedOrderWithTheVersions() {
        DefaultFilterDto filter = new DefaultFilterController(query(), session(Optional.of(PERSON))).current();

        assertThat(filter.version()).isEqualTo(1);
        assertThat(filter.riskWeightSetVersion()).isEqualTo(1);
        assertThat(filter.rules())
                .containsExactly(
                        new RuleDto("LIQUIDITY", "GTE", "50000"),
                        new RuleDto("VOLUME_24H", "GTE", "100000"),
                        new RuleDto("HOLDERS", "GTE", "200"),
                        new RuleDto("AGE_MINUTES", "GTE", "60"),
                        new RuleDto("RISK_SCORE", "LTE", "69"));
    }

    @Test
    void anAdministratorSessionReadsTheSameFilter() {
        Principal admin = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.ADMIN);

        assertThat(new DefaultFilterController(query(), session(Optional.of(admin)))
                        .current()
                        .rules())
                .hasSize(5);
    }

    @Test
    void aFailedReadPropagatesAndIsNeverAnswerdWithADefault() {
        DefaultFilterQuery failing = () -> {
            throw new IllegalStateException("database down");
        };

        assertThatThrownBy(() -> new DefaultFilterController(failing, session(Optional.of(PERSON))).current())
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aVersionOutOfItsDomainIsRefused() {
        assertThatThrownBy(() -> new DefaultFilterVersion(
                        1, BigDecimal.ONE, BigDecimal.ONE, 1, 1, 101, 1, "test", Instant.EPOCH))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() ->
                        new DefaultFilterVersion(0, BigDecimal.ONE, BigDecimal.ONE, 1, 1, 50, 1, "test", Instant.EPOCH))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private DefaultFilterQuery query() {
        return () -> {
            reads.incrementAndGet();
            return new DefaultFilterQuery.DefaultFilter(
                    1,
                    1,
                    List.of(
                            rule(DefaultFilterQuery.Field.LIQUIDITY, DefaultFilterQuery.Operator.GTE, "50000.000000"),
                            rule(DefaultFilterQuery.Field.VOLUME_24H, DefaultFilterQuery.Operator.GTE, "100000.000000"),
                            rule(DefaultFilterQuery.Field.HOLDERS, DefaultFilterQuery.Operator.GTE, "200"),
                            rule(DefaultFilterQuery.Field.AGE_MINUTES, DefaultFilterQuery.Operator.GTE, "60"),
                            rule(DefaultFilterQuery.Field.RISK_SCORE, DefaultFilterQuery.Operator.LTE, "69")));
        };
    }

    private static DefaultFilterQuery.Rule rule(
            DefaultFilterQuery.Field field, DefaultFilterQuery.Operator operator, String value) {
        return new DefaultFilterQuery.Rule(field, operator, new BigDecimal(value));
    }

    private static AuthContext session(Optional<Principal> principal) {
        return new AuthContext() {
            @Override
            public Principal current() {
                return principal.orElseThrow(UnauthenticatedException::new);
            }

            @Override
            public Optional<Principal> optional() {
                return principal;
            }
        };
    }
}
