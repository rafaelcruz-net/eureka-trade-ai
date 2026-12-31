package com.memetrade.botwallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.TestStandings;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261229-cadastro-usuario U4, Step 7, written before the code (BR4.2; NFR5.1; project.md: the withdrawal and the reading
 * of the bot wallet are always available): pending or refused, with the kill switch on or off, with a standing that can
 * be read or not, and, in the two classes below, with the REAL on and off.
 */
abstract class AbstractAccountStandingWalletIT extends AbstractRealOpsIT {

    @MockitoSpyBean
    private AccountStandings standings;

    @Autowired
    private PlatformTransactionManager transactionManager;

    /** Step 10 (NFR8.4): the withdrawal is written while a refusal holds the account; it never asks for that lock. */
    @Test
    void theWithdrawalIsWrittenWhileARefusalHoldsTheAccount() throws Exception {
        OpsPerson person = activePerson();
        deposit(person, 2_000_000_000L);
        try (HeldAccount refusal = HeldAccount.nothingYet(transactionManager, jdbc)) {
            refusal.run(() -> TestStandings.refuseHoldingTheAccount(jdbc, person.tenantId(), person.userId()));

            assertThat(call(
                                    person.person(),
                                    post("/api/v1/real/bot-wallet/withdrawals")
                                            .content("{\"amount\":{\"lamports\":\"100000000\"}}"))
                            .getStatus())
                    .isEqualTo(202);
        }
    }

    @ParameterizedTest
    @CsvSource({
        "PENDING,false,true",
        "PENDING,true,true",
        "PENDING,true,false",
        "REFUSED,false,true",
        "REFUSED,false,false",
        "REFUSED,true,false"
    })
    void theWalletIsReadAndTheMoneyLeaves(String state, boolean killSwitch, boolean readable) throws Exception {
        OpsPerson person = activePerson();
        deposit(person, 2_000_000_000L);
        if (state.equals("PENDING")) {
            TestStandings.makePending(jdbc, person.userId());
        } else {
            TestStandings.makeRefused(jdbc, person.tenantId(), person.userId());
        }
        if (killSwitch) {
            jdbc.sql("update real_kill_switch set active = true, activated_at = now(), activated_by = :a, reason ="
                            + " 'synthetic', version = version + 1, updated_at = now()")
                    .param("a", UUID.randomUUID())
                    .update();
        }
        if (!readable) {
            doThrow(new AccountStandingUnavailable("synthetic")).when(standings).standing(any(), any());
        }

        MockHttpServletResponse wallet = call(person.person(), get("/api/v1/real/bot-wallet"));
        MockHttpServletResponse withdrawal = call(
                person.person(),
                post("/api/v1/real/bot-wallet/withdrawals").content("{\"amount\":{\"lamports\":\"100000000\"}}"));

        assertThat(wallet.getStatus()).as(wallet.getContentAsString()).isEqualTo(200);
        assertThat(withdrawal.getStatus()).as(withdrawal.getContentAsString()).isEqualTo(202);
        String id = body(withdrawal).get("withdrawalId").asText();
        assertThat(call(person.person(), get("/api/v1/real/bot-wallet/withdrawals/" + id))
                        .getStatus())
                .isEqualTo(200);
        assertThat(call(person.person(), get("/api/v1/real/bot-wallet/withdrawals"))
                        .getStatus())
                .isEqualTo(200);
        // Step 13 (BR6.2): what is left in the wallet is read with the REAL on or off, whatever the standing answers.
        assertThat(call(person.person(), get("/api/v1/real/positions")).getStatus())
                .isEqualTo(200);
        // The rest of the REAL is closed for the same person.
        assertThat(call(person.person(), get("/api/v1/real/pnl")).getStatus()).isEqualTo(readable ? 403 : 503);
    }
}
