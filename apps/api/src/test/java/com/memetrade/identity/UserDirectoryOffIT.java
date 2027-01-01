package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.api.UserDirectory;
import com.memetrade.identity.api.UserDirectory.Query;
import com.memetrade.identity.api.UserDirectory.UserRow;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestAccounts.Seeded;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestStandings;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U6, Step 9, written before the code (BR4.6, SD-3): the list with the registration off. */
@Import(CountingDataSourceConfig.class)
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class UserDirectoryOffIT extends AbstractPostgresIT {

    private static final Principal ADMIN = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.ADMIN);

    @Autowired
    private UserDirectory users;

    @Test
    void anAccountNotBlockedIsActiveAndNoDataOfARegistrationIsRead() {
        jdbc.sql("update app_user set status = 'DISABLED' where role = 'BETA_USER'")
                .update();
        Seeded registered = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        Seeded pending = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        Seeded refused = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        TestStandings.makeRefused(jdbc, refused.tenantId(), refused.userId());
        Seeded blocked = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        TestStandings.block(jdbc, blocked.tenantId(), blocked.userId());
        CountingDataSourceConfig.LOG.clear();

        assertThat(page(Optional.empty(), null)).hasSize(4);
        assertThat(page(Optional.of(State.BLOCKED), null)).singleElement().satisfies(row -> {
            assertThat(row.userId()).isEqualTo(blocked.userId());
            assertThat(row.state()).isEqualTo(State.BLOCKED);
            assertThat(row.registration()).isEmpty();
        });
        TestStandings.unblock(jdbc, blocked.userId());
        TestAccounts.setUserStatus(jdbc, blocked.userId(), "DISABLED");
        for (Optional<State> state : List.of(Optional.<State>empty(), Optional.of(State.ACTIVE))) {
            List<UserRow> rows = page(state, null);
            assertThat(rows)
                    .extracting(UserRow::userId)
                    .containsExactlyInAnyOrder(registered.userId(), pending.userId(), refused.userId());
            assertThat(rows).allSatisfy(row -> {
                assertThat(row.state()).isEqualTo(State.ACTIVE);
                assertThat(row.registration()).isEmpty();
            });
        }
        assertThat(page(Optional.empty(), refused.walletAddress()))
                .extracting(UserRow::userId)
                .containsExactly(refused.userId());
        assertThat(page(Optional.empty(), TestRegistrations.EMAIL)).isEmpty();
        assertThat(CountingDataSourceConfig.LOG.statements())
                .noneMatch(sql -> sql.contains("user_registration") || sql.contains("registration_refusal"));

        CountingDataSourceConfig.LOG.clear();
        assertThat(page(Optional.of(State.REGISTRATION_PENDING), null)).isEmpty();
        assertThat(page(Optional.of(State.REGISTRATION_REFUSED), null)).isEmpty();
        assertThat(CountingDataSourceConfig.LOG.statements()).isEmpty();
    }

    private List<UserRow> page(Optional<State> state, String term) {
        return users.page(new Query(state, Optional.ofNullable(term), Optional.empty(), 100), ADMIN)
                .items();
    }
}
