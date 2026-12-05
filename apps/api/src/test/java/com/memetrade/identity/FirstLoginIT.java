package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.FirstLogin;
import com.memetrade.identity.api.FirstLogin.GuestFirstLogin;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.U5AdminRows;
import com.memetrade.testsupport.U5AdminRows.Guest;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 6 of 261201-bot-delete-discovery U5 (BR4.1, BR4.5; NFR3.10; security-design.md SD-5): the first login of the
 * guest accounts. Rows of each case live in a transaction that is rolled back; the read covers every tenant, so the
 * cases look only for their own accounts.
 */
class FirstLoginIT extends AbstractPostgresIT {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    @Autowired
    private FirstLogin firstLogin;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private U5AdminRows rows;

    @BeforeEach
    void rows() {
        rows = new U5AdminRows(jdbc);
    }

    private void rolledBack(Runnable body) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            body.run();
            status.setRollbackOnly();
        });
    }

    @Test
    void aGuestAccountHasItsFirstLoginAndNoWallet() {
        rolledBack(() -> {
            Guest guest = rows.guest(AT);

            List<GuestFirstLogin> logins = firstLogin.guestFirstLogins();

            assertThat(logins).contains(new GuestFirstLogin(guest.tenantId(), AT));
            assertThat(logins.toString()).doesNotContain(guest.wallet());
        });
    }

    @Test
    void anAdministratorAccountIsLeftOut() {
        rolledBack(() -> {
            Guest admin = rows.account("ADMIN", "ACTIVE", AT);

            assertThat(firstLogin.guestFirstLogins())
                    .extracting(GuestFirstLogin::tenantId)
                    .doesNotContain(admin.tenantId());
        });
    }

    @Test
    void anAnonymizedAccountIsLeftOut() {
        rolledBack(() -> {
            Guest anonymized = rows.account("BETA_USER", "ANONYMIZED", AT);
            Guest active = rows.guest(AT.plusSeconds(1));

            assertThat(firstLogin.guestFirstLogins())
                    .extracting(GuestFirstLogin::tenantId)
                    .doesNotContain(anonymized.tenantId())
                    .contains(active.tenantId());
        });
    }
}
