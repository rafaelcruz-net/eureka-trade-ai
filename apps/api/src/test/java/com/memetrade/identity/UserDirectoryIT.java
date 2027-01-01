package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.api.UserDirectory;
import com.memetrade.identity.api.UserDirectory.Position;
import com.memetrade.identity.api.UserDirectory.Query;
import com.memetrade.identity.api.UserDirectory.UserPage;
import com.memetrade.identity.api.UserDirectory.UserRow;
import com.memetrade.identity.api.UserDirectoryUnavailable;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.standing.AccountFacts;
import com.memetrade.identity.domain.standing.StandingRule;
import com.memetrade.shared.error.ApiException;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestAccounts.Seeded;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestStandings;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U6, Step 9, written before the code (BR4.1 to BR4.5; NFR4.1, NFR7.1, NFR7.7, NFR7.8; SD-3,
 * PD-1): the list and the search of the people with an account, on PostgreSQL.
 */
@Import(CountingDataSourceConfig.class)
class UserDirectoryIT extends AbstractPostgresIT {

    /** Later than every account of the other tests, so the ones of this class come first. */
    private static final Instant BASE = Instant.parse("2026-02-01T00:00:00Z");

    private static final Principal ADMIN = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.ADMIN);

    @Autowired
    private UserDirectory users;

    @Autowired
    private RegistrationService creation;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void noOther() {
        // The accounts of the other classes leave the list; their rows stay.
        jdbc.sql("update app_user set status = 'DISABLED' where role = 'BETA_USER'")
                .update();
        jdbc.sql("delete from user_registration").update();
    }

    @AfterEach
    void nothingLeft() {
        TestStandings.noBlocks(jdbc);
        jdbc.sql("update app_user set status = 'DISABLED' where role = 'BETA_USER'")
                .update();
    }

    /** BR4.2: every combination of what is stored, with the state of the row and the filter against the one rule. */
    @Test
    void theStateOfTheRowAndTheFilterAreTheOnesOfTheRule() {
        record Case(
                Role role,
                String status,
                boolean blocked,
                boolean registered,
                Optional<RegistrationRefusal> refusal,
                UUID userId) {}
        List<Case> cases = new ArrayList<>();
        for (Role role : Role.values()) {
            for (String status : List.of("ACTIVE", "DISABLED")) {
                for (int stored = 0; stored < 4; stored++) {
                    boolean registered = stored % 2 == 0;
                    boolean blocked = stored < 2;
                    for (RegistrationRefusal refusal : new RegistrationRefusal[] {
                        null, RegistrationRefusal.UNDERAGE, RegistrationRefusal.CPF_IN_USE
                    }) {
                        Seeded account = at(cases.size());
                        TestStandings.makePending(jdbc, account.userId());
                        if (registered) {
                            TestStandings.makeActive(jdbc, account.tenantId(), account.userId());
                        }
                        if (blocked) {
                            TestStandings.block(jdbc, account.tenantId(), account.userId());
                        }
                        if (refusal != null) {
                            jdbc.sql("insert into registration_refusal (user_id, tenant_id, reason, refused_at)"
                                            + " values (:u, :t, :r, now())")
                                    .param("u", account.userId())
                                    .param("t", account.tenantId())
                                    .param("r", refusal.name())
                                    .update();
                        }
                        jdbc.sql("update app_user set role = :role, status = :status where user_id = :u")
                                .param("role", role.name())
                                .param("status", status)
                                .param("u", account.userId())
                                .update();
                        cases.add(new Case(
                                role, status, blocked, registered, Optional.ofNullable(refusal), account.userId()));
                    }
                }
            }
        }
        List<UserRow> all = page(Optional.empty(), null, null, 100).items();

        for (Case one : cases) {
            Optional<UserRow> row = all.stream()
                    .filter(found -> found.userId().equals(one.userId()))
                    .findFirst();
            if (one.role() != Role.BETA_USER || !one.status().equals("ACTIVE")) {
                assertThat(row).as(one.toString()).isEmpty();
                continue;
            }
            State expected = StandingRule.of(
                            new AccountFacts(one.role(), true, one.blocked(), one.registered(), one.refusal()))
                    .state();
            assertThat(row.orElseThrow().state()).as(one.toString()).isEqualTo(expected);
            for (State filter : State.values()) {
                assertThat(page(Optional.of(filter), null, null, 100).items().stream()
                                .anyMatch(found -> found.userId().equals(one.userId())))
                        .as(one + " with the filter " + filter)
                        .isEqualTo(filter == expected);
            }
        }
        assertThat(cases).hasSize(Role.values().length * 24);
    }

    /** BR4.1: newest first, with the same instant untied by the id, and a new account never moves the next page. */
    @Test
    void thePagesNeitherRepeatNorSkipWhenAnAccountEntersInTheMiddle() {
        List<UUID> seeded = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            seeded.add(at(i / 2).userId());
        }
        UserPage first = page(Optional.empty(), null, null, 3);
        UUID newcomer = at(50).userId();
        UserPage second = page(Optional.empty(), null, first.next().orElseThrow(), 3);
        UserPage third = page(Optional.empty(), null, second.next().orElseThrow(), 3);

        List<UserRow> read = new ArrayList<>(first.items());
        read.addAll(second.items());
        read.addAll(third.items());
        assertThat(read).extracting(UserRow::userId).containsExactlyInAnyOrderElementsOf(seeded);
        assertThat(read).extracting(UserRow::createdAt).isSortedAccordingTo((a, b) -> b.compareTo(a));
        assertThat(third.next()).isEmpty();
        assertThat(page(Optional.empty(), null, null, 3).items().getFirst().userId())
                .isEqualTo(newcomer);
        assertThat(page(Optional.empty(), null, null, 8).next())
                .as("a page exactly full has no next one")
                .isEmpty();
    }

    /** BR4.2, BR4.3: what each row has. The age is the one of the day in São Paulo. */
    @Test
    void aRowHasThePersonWithTheAgeOfTheDayAndTheCpfMasked() {
        clock.set(Instant.parse("2026-05-18T02:59:00Z"));
        Seeded brazilian = registered(
                1,
                new RegistrationInput(
                        "Pessoa Exemplo", "exemplo@example.test", "BR", "1990-05-18", TestCpfs.number(8401)));
        Seeded abroad =
                registered(2, new RegistrationInput("Outra Exemplo", "outra@example.test", "PT", "1996-02-29", null));

        UserRow row = only(brazilian);
        assertThat(row.walletAddress()).isEqualTo(brazilian.walletAddress());
        assertThat(row.createdAt()).isEqualTo(BASE.plus(Duration.ofMinutes(1)));
        assertThat(row.registration().orElseThrow().age())
                .as("still the 17th of May in São Paulo")
                .isEqualTo(35);
        assertThat(row.registration().orElseThrow().cpfMasked())
                .contains("***." + TestCpfs.punctuated(8401).substring(4, 11) + "-**");
        assertThat(row.toString()).doesNotContain("Exemplo", "example.test", brazilian.walletAddress());
        assertThat(row.registration().orElseThrow().toString()).doesNotContain("Exemplo", "example.test");
        assertThat(only(abroad).registration().orElseThrow().cpfMasked()).isEmpty();

        clock.advance(Duration.ofMinutes(1));
        assertThat(only(brazilian).registration().orElseThrow().age()).isEqualTo(36);

        // One damaged CPF never hides the other rows.
        jdbc.sql("update user_registration set cpf_encrypted = decode(repeat('ab', 40), 'hex') where user_id = :u")
                .param("u", brazilian.userId())
                .update();
        assertThat(only(brazilian).registration().orElseThrow().cpfMasked()).contains(CpfMasker.FULL_MASK);
        assertThat(page(Optional.empty(), null, null, 10).items()).hasSize(2);
    }

    /** BR4.4: a part of the name or of the e-mail, whatever the case; the signs of the pattern are common letters. */
    @Test
    void theTermIsAPartOfTheNameOrTheEmailAndItsSignsAreLetters() {
        Seeded percent = person(1, "Ana 100% Exemplo", "ana@example.test");
        Seeded underline = person(2, "Bia Exemplo", "bia_exemplo@example.test");
        Seeded slash = person(3, "Caio \\ Exemplo", "caio@example.test");
        Seeded accent = person(4, "Érica Conceição", "erica@example.test");

        assertThat(found("0%")).containsExactly(percent.userId());
        assertThat(found("a_e")).containsExactly(underline.userId());
        assertThat(found("\\ e")).containsExactly(slash.userId());
        assertThat(found("éRICA CONCEIÇÃO")).containsExactly(accent.userId());
        assertThat(found("ANA@EX")).containsExactly(percent.userId());
        assertThat(found("exemplo")).containsExactly(slash.userId(), underline.userId(), percent.userId());
        assertThat(found("%%")).isEmpty();
        assertThat(found("nobody at all")).isEmpty();
    }

    @Test
    void theWalletIsFoundOnlyByTheWholeAddressAndTheFilterGoesWithTheTerm() {
        Seeded person = person(1, "Ana Exemplo", "ana@example.test");
        Seeded pending = at(2);
        TestStandings.makePending(jdbc, pending.userId());

        assertThat(found(person.walletAddress())).containsExactly(person.userId());
        assertThat(found(pending.walletAddress())).containsExactly(pending.userId());
        assertThat(found(person.walletAddress().substring(1))).isEmpty();
        assertThat(found(person.walletAddress().substring(0, 20))).isEmpty();
        assertThat(page(Optional.of(State.REGISTRATION_PENDING), "exemplo", null, 10)
                        .items())
                .isEmpty();
        assertThat(page(Optional.of(State.REGISTRATION_PENDING), pending.walletAddress(), null, 10)
                        .items())
                .extracting(UserRow::userId)
                .containsExactly(pending.userId());
        assertThat(page(Optional.of(State.ACTIVE), "exemplo", null, 10).items())
                .extracting(UserRow::userId)
                .containsExactly(person.userId());
    }

    @Test
    void aDeletedAccountAndAnAdministratorAreNeverThere() {
        Seeded deleted = person(1, "Ana Exemplo", "ana@example.test");
        Seeded administrator = person(2, "Bia Exemplo", "bia@example.test");
        jdbc.sql("update app_user set status = 'ANONYMIZED' where user_id = :u")
                .param("u", deleted.userId())
                .update();
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :u")
                .param("u", administrator.userId())
                .update();

        assertThat(page(Optional.empty(), null, null, 10).items()).isEmpty();
        assertThat(found("exemplo")).isEmpty();
        assertThat(found(administrator.walletAddress())).isEmpty();
    }

    /** NFR4.1: the module refuses any other role by itself, before it reads anything. */
    @Test
    void anyOtherRoleIsRefusedWithoutReading() {
        Principal guest = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);
        CountingDataSourceConfig.LOG.clear();

        for (Principal other : new Principal[] {guest, null}) {
            assertThatThrownBy(() -> users.page(query(Optional.empty(), null, null, 10), other))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("administrator");
        }
        assertThat(CountingDataSourceConfig.LOG.count("app_user")).isZero();
    }

    /** SD-8: the term never leaves in a failure of the database. */
    @Test
    void aFailureOfTheDatabaseLeavesOnlyItsState() {
        connect(OWNER)
                .sql("alter table registration_refusal rename to registration_refusal_away")
                .update();
        try {
            assertThatThrownBy(() -> page(Optional.empty(), "sondagem8213", null, 10))
                    .isInstanceOf(UserDirectoryUnavailable.class)
                    .hasMessage("The accounts could not be read (SQLState 42P01)")
                    .hasNoCause();
        } finally {
            connect(OWNER)
                    .sql("alter table registration_refusal_away rename to registration_refusal")
                    .update();
        }
        assertThat(query(Optional.empty(), "sondagem8213", null, 10).toString()).doesNotContain("sondagem8213");
    }

    /** NFR7.1, NFR7.7: 1,000 accounts and the largest page: one query for each page, p95 within one second. */
    @Test
    void aPageOfAThousandAccountsIsOneQueryWithinTheLimit() {
        for (int i = 0; i < 1000; i++) {
            registered(
                    i,
                    new RegistrationInput(
                            "Pessoa Exemplo " + i,
                            "pessoa" + i + "@example.test",
                            "BR",
                            "1990-05-17",
                            TestCpfs.number(20_000 + i)));
        }
        // U7, NFR7.7: 100 of them blocked.
        jdbc.sql("insert into account_block (user_id, tenant_id, reason, admin_id, blocked_at)"
                        + " select user_id, tenant_id, 'Motivo de teste', user_id, now() from app_user"
                        + " where role = 'BETA_USER' and status = 'ACTIVE' order by created_at limit 100")
                .update();
        users.page(query(Optional.empty(), null, null, 100), ADMIN);
        CountingDataSourceConfig.LOG.clear();

        List<Long> millis = IntStream.range(0, 20)
                .mapToObj(run -> {
                    long started = System.nanoTime();
                    UserPage page = page(
                            List.of(Optional.<State>empty(), Optional.of(State.ACTIVE), Optional.of(State.BLOCKED))
                                    .get(run % 3),
                            run % 2 == 0 ? null : "exemplo",
                            new Position(BASE.plus(Duration.ofDays(1)), UUID.randomUUID()),
                            100);
                    assertThat(page.items()).hasSize(100);
                    return Duration.ofNanos(System.nanoTime() - started).toMillis();
                })
                .sorted()
                .toList();

        assertThat(CountingDataSourceConfig.LOG.statements()).hasSize(20);
        assertThat(millis.get(18)).as("p95 of " + millis).isLessThanOrEqualTo(1000);
    }

    // ------------------------------------------------------------------ helpers

    private Seeded at(int minutes) {
        Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        jdbc.sql("update app_user set created_at = :at where user_id = :u")
                .param("at", Timestamp.from(BASE.plus(Duration.ofMinutes(minutes))))
                .param("u", account.userId())
                .update();
        return account;
    }

    private Seeded person(int minutes, String name, String email) {
        return registered(minutes, new RegistrationInput(name, email, "PT", "1990-05-17", null));
    }

    private Seeded registered(int minutes, RegistrationInput input) {
        Seeded account = at(minutes);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> assertThat(
                        creation.create(account.tenantId(), account.userId(), input, Optional.empty()))
                .isInstanceOf(RegistrationService.Creation.Created.class));
        return account;
    }

    private UserRow only(Seeded account) {
        return page(Optional.empty(), account.walletAddress(), null, 10).items().getFirst();
    }

    private List<UUID> found(String term) {
        return page(Optional.empty(), term, null, 100).items().stream()
                .map(UserRow::userId)
                .toList();
    }

    private UserPage page(Optional<State> state, String term, Position after, int limit) {
        return users.page(query(state, term, after, limit), ADMIN);
    }

    private static Query query(Optional<State> state, String term, Position after, int limit) {
        return new Query(state, Optional.ofNullable(term), Optional.ofNullable(after), limit);
    }
}
