package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.domain.registration.CpfProtector;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.registration.RegistrationService.Creation;
import com.memetrade.identity.domain.registration.RegistrationStorageException;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.registration.StoredRegistration;
import com.memetrade.identity.infra.cpf.CpfVault;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U1, Step 8, written before the code (BR2.5, F4; NFR7.7, NFR7.9, NFR8.2; ED-1, RD-2): the
 * registration on PostgreSQL. One CPF has one account, the database decides, and nobody sees an error of the database.
 */
class JdbcRegistrationStoreIT extends AbstractPostgresIT {

    private static final String EMAIL = "pessoa@example.test";

    @Autowired
    private RegistrationStore store;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private RegistrationService service;
    private CpfProtector vault;
    private TransactionTemplate transactions;

    @BeforeEach
    void theServiceOfTheDomainOnTheRealStore() {
        jdbc.sql("delete from user_registration").update();
        transactions = new TransactionTemplate(transactionManager);
        vault = new CpfVault(key("a"), key("f"), new SecureRandom(), () -> {});
        service = new RegistrationService(new RegistrationChecks(clock), store, vault, clock);
    }

    @Test
    void writesAndReadsAPersonOfBrazilWithTheCpfProtected() {
        TestAccounts.Seeded account = account();

        assertThat(create(account, brazil(1))).isInstanceOf(Creation.Created.class);

        StoredRegistration stored =
                store.find(account.tenantId(), account.userId()).orElseThrow();
        assertThat(stored.accountId()).isEqualTo(account.userId());
        assertThat(stored.tenantId()).isEqualTo(account.tenantId());
        assertThat(stored.fullName()).isEqualTo("Pessoa de Teste");
        assertThat(stored.email()).isEqualTo(EMAIL);
        assertThat(stored.country()).isEqualTo("BR");
        assertThat(stored.birthDate()).isEqualTo(LocalDate.parse("1990-05-17"));
        assertThat(stored.version()).isEqualTo(1);
        assertThat(stored.createdAt()).isEqualTo(clock.instant()).isEqualTo(stored.updatedAt());
        ProtectedCpf cpf = stored.cpf().orElseThrow();
        assertThat(vault.masked(account.userId(), cpf.encrypted(), cpf.keyVersion()))
                .isEqualTo("***." + TestCpfs.punctuated(1).substring(4, 11) + "-**");
        assertThat(stored.toString()).doesNotContain("Pessoa", EMAIL, "1990", cpf.fingerprint());
        // Another tenant never reads it.
        assertThat(store.find(UUID.randomUUID(), account.userId())).isEmpty();
    }

    @Test
    void writesPeopleOfAnotherCountryWithoutACpfAndWithTheSameEmail() {
        TestAccounts.Seeded first = account();
        TestAccounts.Seeded second = account();

        assertThat(create(first, portugal())).isInstanceOf(Creation.Created.class);
        assertThat(create(second, portugal())).isInstanceOf(Creation.Created.class);

        assertThat(store.find(first.tenantId(), first.userId()).orElseThrow().cpf())
                .isEmpty();
    }

    /** ED-3, RD-2: zero rows, not an error, so the transaction of the caller is still usable. */
    @Test
    void aRepeatedCpfWritesNothingAndLeavesTheTransactionUsable() {
        TestAccounts.Seeded first = account();
        TestAccounts.Seeded second = account();
        create(first, brazil(2));

        Creation result = transactions.execute(status -> {
            Creation repeated = service.create(second.tenantId(), second.userId(), brazil(2), Optional.empty());
            assertThat(jdbc.sql("select 1").query(Integer.class).single()).isEqualTo(1);
            return repeated;
        });

        assertThat(result).isInstanceOf(Creation.CpfInUse.class);
        assertThat(store.find(second.tenantId(), second.userId())).isEmpty();
        assertThat(rows()).isEqualTo(1);
    }

    @Test
    void aSecondRegistrationOfTheSameAccountIsAlreadyComplete() {
        TestAccounts.Seeded account = account();
        create(account, brazil(3));

        assertThat(create(account, brazil(4))).isInstanceOf(Creation.AlreadyComplete.class);
        assertThat(create(account, portugal())).isInstanceOf(Creation.AlreadyComplete.class);
        assertThat(rows()).isEqualTo(1);
    }

    @Test
    void theChecksAreRepeatedAndARefusalWritesNothing() {
        TestAccounts.Seeded account = account();
        assertThat(create(account, new RegistrationInput("Pessoa", EMAIL, "PT", "1990-05-17", null)))
                .isInstanceOf(Creation.Invalid.class);
        assertThat(create(account, new RegistrationInput("Pessoa de Teste", EMAIL, "PT", "2015-05-17", null)))
                .isInstanceOf(Creation.Underage.class);
        Creation mismatch = transactions.execute(status -> service.create(
                account.tenantId(), account.userId(), portugal(), EmailAddress.parse("outra@example.test")));
        assertThat(mismatch).isInstanceOf(Creation.EmailMismatch.class);
        assertThat(rows()).isZero();
    }

    /** F4: two creations of one CPF at the same time, 20 times; always exactly one registration. */
    @Test
    void twoSimultaneousWritesOfOneCpfGiveOneRegistration() {
        for (int round = 0; round < 20; round++) {
            RegistrationInput input = brazil(100 + round);
            TestAccounts.Seeded first = account();
            TestAccounts.Seeded second = account();

            List<Concurrently.Outcome<Creation>> outcomes =
                    Concurrently.run(() -> create(first, input), () -> create(second, input));

            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            assertThat(outcomes)
                    .extracting(outcome -> outcome.value().getClass().getSimpleName())
                    .as("round %d", round)
                    .containsExactlyInAnyOrder("Created", "CpfInUse");
            assertThat(rows()).isEqualTo(round + 1);
        }
    }

    /** F4: the second waits; when the first is undone, the second concludes. */
    @Test
    void theFirstUndoneFreesTheSecond() throws Exception {
        TestAccounts.Seeded first = account();
        TestAccounts.Seeded second = account();
        CountDownLatch written = new CountDownLatch(1);

        List<Concurrently.Outcome<Creation>> outcomes = Concurrently.run(
                () -> transactions.execute(status -> {
                    Creation result = service.create(first.tenantId(), first.userId(), brazil(5), Optional.empty());
                    written.countDown();
                    waitUntilSomeoneWaitsForALock();
                    status.setRollbackOnly();
                    return result;
                }),
                () -> {
                    assertThat(written.await(10, TimeUnit.SECONDS)).isTrue();
                    return create(second, brazil(5));
                });

        assertThat(outcomes).allSatisfy(outcome -> assertThat(outcome.value()).isInstanceOf(Creation.Created.class));
        assertThat(store.find(first.tenantId(), first.userId())).isEmpty();
        assertThat(store.find(second.tenantId(), second.userId())).isPresent();
    }

    @Test
    void writingAndErasingRequireAnOpenTransaction() {
        TestAccounts.Seeded account = account();
        assertThatThrownBy(() -> service.create(account.tenantId(), account.userId(), portugal(), Optional.empty()))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> store.erase(account.tenantId(), account.userId()))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(rows()).isZero();
    }

    /** SD-6: a failure of the database leaves only with its state, never with a value or the original cause. */
    @Test
    void aFailureOfTheDatabaseHidesTheValues() {
        assertThatThrownBy(() -> create(
                        new TestAccounts.Seeded(UUID.randomUUID(), UUID.randomUUID(), SyntheticIds.mint()), brazil(6)))
                .isInstanceOf(RegistrationStorageException.class)
                .hasMessage("The registration storage failed (SQLState 23503)")
                .hasNoCause();
    }

    /** NFR7.7: with 10,000 rows, the lookups by account and by fingerprint use the indexes of the migration 0040. */
    @Test
    void theLookupsUseTheIndexesWithTenThousandRows() {
        TestAccounts.Seeded owner = account();
        jdbc.sql("""
                        insert into app_user (user_id, tenant_id, role, status, created_at)
                        select gen_random_uuid(), :tenant, 'BETA_USER', 'ACTIVE', now() from generate_series(1, 10000)
                        """).param("tenant", owner.tenantId()).update();
        jdbc.sql("""
                        insert into user_registration (user_id, tenant_id, full_name, email, country, birth_date,
                                                       cpf_encrypted, cpf_key_version, cpf_fingerprint, created_at,
                                                       updated_at)
                        select user_id, tenant_id, 'Pessoa de Teste', 'pessoa@example.test', 'BR', date '1990-01-01',
                               '\\x00'::bytea, 1, 'plan-' || user_id, now(), now()
                        from app_user where tenant_id = :tenant and user_id <> :owner
                        """)
                .param("tenant", owner.tenantId())
                .param("owner", owner.userId())
                .update();
        connect(OWNER).sql("analyze user_registration").update();
        try {
            assertThat(plan(JdbcRegistrationStore.FIND, Map.of("tenant", owner.tenantId(), "user", owner.userId())))
                    .contains("user_registration_pk")
                    .doesNotContain("Seq Scan");
            assertThat(plan(
                            "select user_id from user_registration where cpf_fingerprint = :fingerprint",
                            Map.of("fingerprint", "plan-x")))
                    .contains("uq_user_registration_cpf_fingerprint")
                    .doesNotContain("Seq Scan");
        } finally {
            jdbc.sql("delete from user_registration").update();
            connect(OWNER)
                    .sql("delete from app_user where tenant_id = :tenant and user_id <> :owner")
                    .param("tenant", owner.tenantId())
                    .param("owner", owner.userId())
                    .update();
        }
    }

    private Creation create(TestAccounts.Seeded account, RegistrationInput input) {
        return transactions.execute(
                status -> service.create(account.tenantId(), account.userId(), input, Optional.empty()));
    }

    private TestAccounts.Seeded account() {
        TestAccounts.Seeded account = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        // Whatever the shared seed stores for the person, this test starts without a registration.
        jdbc.sql("delete from user_registration where user_id = :id")
                .param("id", account.userId())
                .update();
        return account;
    }

    private long rows() {
        return jdbc.sql("select count(*) from user_registration")
                .query(Long.class)
                .single();
    }

    /** The second transaction is really waiting for the first one before the first is undone. */
    private void waitUntilSomeoneWaitsForALock() {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            long waiting = connect(SUPERUSER)
                    .sql("select count(*) from pg_stat_activity where wait_event_type = 'Lock'"
                            + " and query ilike '%user_registration%'")
                    .query(Long.class)
                    .single();
            if (waiting > 0) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new IllegalStateException("No transaction waited for the first one");
    }

    private String plan(String sql, Map<String, Object> parameters) {
        return String.join(
                "\n",
                jdbc.sql("explain " + sql)
                        .params(parameters)
                        .query(String.class)
                        .list());
    }

    private static RegistrationInput brazil(int person) {
        return new RegistrationInput("Pessoa de Teste", EMAIL, "BR", "1990-05-17", TestCpfs.number(person));
    }

    private static RegistrationInput portugal() {
        return new RegistrationInput("Pessoa de Teste", EMAIL, "PT", "1990-05-17", null);
    }

    private static byte[] key(String letter) {
        return letter.repeat(32).getBytes(StandardCharsets.US_ASCII);
    }
}
