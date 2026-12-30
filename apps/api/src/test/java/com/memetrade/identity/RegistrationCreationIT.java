package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.domain.account.GuestAccountRepository;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.login.LoginVerificationService;
import com.memetrade.identity.domain.login.LoginVerificationService.VerifyCommand;
import com.memetrade.identity.domain.login.RejectionReason;
import com.memetrade.identity.domain.login.VerificationOutcome;
import com.memetrade.identity.domain.registration.CpfInUseException;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.session.SessionRepository;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U1, Step 10, written before the code (F3, F4; BR4.5 to BR4.7, BR6.1; NFR5.1, NFR8.1, NFR8.3):
 * account, wallet, registration, used invitation, acceptance, events and session are born together or not at all.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=true")
class RegistrationCreationIT extends AbstractU3IT {

    @MockitoSpyBean
    private GuestAccountRepository guests;

    @MockitoSpyBean
    private RegistrationStore store;

    @MockitoSpyBean
    private InviteRepository invites;

    @MockitoSpyBean
    private AuditEventPublisher audit;

    @MockitoSpyBean
    private SessionRepository sessions;

    @Autowired
    private LoginVerificationService verification;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private final TestWallet wallet = TestWallet.generate();

    @BeforeEach
    void noRegistration() {
        jdbc.sql("delete from user_registration").update();
    }

    @AfterEach
    void restore() {
        reset(guests, store, invites, audit, sessions);
    }

    @Test
    void everythingIsWrittenTogetherAndTheInvitationLosesTheEmail() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();

        VerificationOutcome outcome = verification.verify(command(invite, wallet, TestRegistrations.brazil(1)));

        assertThat(outcome).isInstanceOf(VerificationOutcome.Accepted.class);
        UUID userId = userOf(wallet);
        assertThat(jdbc.sql("select tenant_id, country, cpf_key_version from user_registration where user_id = :u")
                        .param("u", userId)
                        .query()
                        .singleRow())
                .isEqualTo(Map.of("tenant_id", invite.tenantId(), "country", "BR", "cpf_key_version", 1));
        assertThat(inviteState(invite)).isEqualTo("USED|null");
        assertThat(count("select count(*) from terms_acceptance where user_id = cast(:p as uuid)", userId))
                .isEqualTo(1);
        assertThat(count("select count(*) from user_session where user_id = cast(:p as uuid)", userId))
                .isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, AuditActions.ACCOUNT_CREATED, "invite:" + invite.inviteId()))
                .isEqualTo(1);
        List<String> completed = OutboxEvents.payloads(jdbc, AuditActions.REGISTRATION_COMPLETED).stream()
                .filter(payload -> payload.contains(userId.toString()))
                .toList();
        assertThat(completed).hasSize(1);
        JsonNode event = json.readTree(completed.getFirst());
        assertThat(event.get("tenantId").asText()).isEqualTo(invite.tenantId().toString());
        assertThat(event.get("details")).isEmpty();
        assertThat(completed.getFirst())
                .doesNotContain(TestRegistrations.EMAIL, TestRegistrations.FULL_NAME, TestCpfs.number(1));
    }

    @Test
    void aFailureOfAnyWriteLeavesNothingBehind() {
        IllegalStateException injected = new IllegalStateException("injected");
        List<Runnable> failures = List.of(
                () -> doThrow(injected).when(guests).createGuest(any(), any(), any(), any(), any()),
                // The writing requires an open transaction, which the stubbing does not have: the target is stubbed.
                () -> doThrow(injected)
                        .when(AopTestUtils.<RegistrationStore>getUltimateTargetObject(store))
                        .insert(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(invites).markUsed(any(), any(), any()),
                () -> doThrow(injected).when(guests).recordAcceptance(any()),
                () -> doThrow(injected)
                        .when(AopTestUtils.<AuditEventPublisher>getUltimateTargetObject(audit))
                        .publish(
                                argThat(event -> event != null && AuditActions.ACCOUNT_CREATED.equals(event.action()))),
                () -> doThrow(injected)
                        .when(AopTestUtils.<AuditEventPublisher>getUltimateTargetObject(audit))
                        .publish(argThat(
                                event -> event != null && AuditActions.REGISTRATION_COMPLETED.equals(event.action()))),
                () -> doThrow(injected).when(sessions).insert(any()));
        for (int i = 0; i < failures.size(); i++) {
            TestInvites.Created invite = TestInvites.pending(jdbc).insert();
            TestWallet person = TestWallet.generate();
            VerifyCommand command = command(invite, person, TestRegistrations.brazil(10));
            failures.get(i).run();

            assertThatThrownBy(() -> verification.verify(command))
                    .as("write %d", i)
                    .isSameAs(injected);

            restore();
            assertNothingOf(invite, person);
            assertThat(OutboxEvents.reasonsForWallet(jdbc, AuditActions.LOGIN_REJECTED, person.address()))
                    .isEmpty();
            // Nothing was spent either: the very same signature works once the write works.
            assertThat(verification.verify(command)).isInstanceOf(VerificationOutcome.Accepted.class);
            jdbc.sql("delete from user_registration").update();
        }
    }

    @Test
    void aCpfInUseUndoesEverythingAndThenLeavesOneEventAndTheMessageSpent() {
        TestInvites.Created first = TestInvites.pending(jdbc).insert();
        verification.verify(command(first, TestWallet.generate(), TestRegistrations.brazil(20)));
        TestInvites.Created second = TestInvites.pending(jdbc).insert();
        VerifyCommand command = command(second, wallet, TestRegistrations.brazil(20));

        VerificationOutcome outcome = verifyLikeTheRoute(command);

        assertThat(outcome).isEqualTo(new VerificationOutcome.Rejected(RejectionReason.CPF_IN_USE));
        assertNothingOf(second, wallet);
        assertThat(OutboxEvents.reasonsForWallet(jdbc, AuditActions.LOGIN_REJECTED, wallet.address()))
                .containsExactly("CPF_IN_USE");
        assertThat(verifyLikeTheRoute(command))
                .isEqualTo(new VerificationOutcome.Rejected(RejectionReason.NONCE_ALREADY_USED));
        // The invitation is still good for a CPF of nobody.
        assertThat(verification.verify(command(second, wallet, TestRegistrations.brazil(21))))
                .isInstanceOf(VerificationOutcome.Accepted.class);
    }

    @Test
    void twoPeopleWithOneCpfAtTheSameTimeGiveOneAccount() {
        TestInvites.Created firstInvite = TestInvites.pending(jdbc).insert();
        TestInvites.Created secondInvite = TestInvites.pending(jdbc).insert();
        VerifyCommand first = command(firstInvite, TestWallet.generate(), TestRegistrations.brazil(30));
        VerifyCommand second = command(secondInvite, TestWallet.generate(), TestRegistrations.brazil(30));

        List<Concurrently.Outcome<VerificationOutcome>> outcomes =
                Concurrently.run(() -> verifyLikeTheRoute(first), () -> verifyLikeTheRoute(second));

        assertThat(outcomes)
                .extracting(outcome -> outcome.value().getClass().getSimpleName())
                .containsExactlyInAnyOrder("Accepted", "Rejected");
        assertThat(List.of(inviteState(firstInvite), inviteState(secondInvite)))
                .containsExactlyInAnyOrder("USED|null", "PENDING|" + TestRegistrations.EMAIL);
        assertThat(count("select count(*) from user_registration where country = :p", "BR"))
                .isEqualTo(1);
    }

    /** BR4.4: the five attempts count although each one was undone. */
    @Test
    void theAttemptsOfAnInvitationCountEvenWhenTheyAreUndone() {
        verification.verify(
                command(TestInvites.pending(jdbc).insert(), TestWallet.generate(), TestRegistrations.brazil(40)));
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(verifyLikeTheRoute(command(invite, wallet, TestRegistrations.brazil(40))))
                    .isEqualTo(new VerificationOutcome.Rejected(RejectionReason.CPF_IN_USE));
        }

        assertThat(verifyLikeTheRoute(command(invite, wallet, TestRegistrations.brazil(41))))
                .isInstanceOf(VerificationOutcome.AttemptsExhausted.class);

        assertNothingOf(invite, wallet);
        assertThat(OutboxEvents.reasonsForWallet(jdbc, AuditActions.LOGIN_REJECTED, wallet.address()))
                .hasSize(5);
    }

    /** What {@code AuthController} does with a refusal that needs the transaction undone (BR4.6). */
    private VerificationOutcome verifyLikeTheRoute(VerifyCommand command) {
        try {
            return verification.verify(command);
        } catch (CpfInUseException undone) {
            return verification.rejectAfterRollback(command, RejectionReason.CPF_IN_USE);
        }
    }

    private VerifyCommand command(TestInvites.Created invite, TestWallet person, RegistrationInput registration) {
        try {
            String message =
                    new AuthFlow(mvc, json).challenge(person).get("message").asText();
            return new VerifyCommand(
                    person.address(),
                    message,
                    person.sign(message),
                    "PHANTOM",
                    "corr",
                    invite.code(),
                    "v1",
                    registration);
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private void assertNothingOf(TestInvites.Created invite, TestWallet person) {
        assertThat(count("select count(*) from wallet where address = :p", person.address()))
                .isZero();
        for (String table : List.of("app_user", "user_registration", "terms_acceptance")) {
            assertThat(count(
                            "select count(*) from " + table + " where tenant_id = cast(:p as uuid)", invite.tenantId()))
                    .as(table)
                    .isZero();
        }
        assertThat(inviteState(invite)).isEqualTo("PENDING|" + TestRegistrations.EMAIL);
        assertThat(OutboxEvents.count(jdbc, AuditActions.ACCOUNT_CREATED, "invite:" + invite.inviteId()))
                .isZero();
    }

    private String inviteState(TestInvites.Created invite) {
        return jdbc.sql("select status || '|' || coalesce(email, 'null') from invite where invite_id = :id")
                .param("id", invite.inviteId())
                .query(String.class)
                .single();
    }

    private UUID userOf(TestWallet person) {
        return jdbc.sql("select user_id from wallet where address = :a")
                .param("a", person.address())
                .query(UUID.class)
                .single();
    }

    private long count(String sql, Object parameter) {
        return jdbc.sql(sql).param("p", parameter.toString()).query(Long.class).single();
    }
}
