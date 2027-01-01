package com.memetrade.botwallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.testsupport.TestStandings;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * 261229-cadastro-usuario U7, Step 7, written before the code (BR4.3; NFR5.1; AC6.2.7; project.md: the withdrawal and
 * the reading of the bot wallet are always available): a blocked account in every combination of registration, kill
 * switch, acceptance of the terms and a standing that can be read or not. The four classes below cross them with the
 * REAL and the registration on and off.
 */
abstract class AbstractAccountBlockedWalletIT extends AbstractRealOpsIT {

    @MockitoSpyBean
    private AccountStandings standings;

    static Stream<Arguments> everyCombination() {
        return Stream.of("ACTIVE", "PENDING", "REFUSED").flatMap(registration -> Stream.of(false, true)
                .flatMap(killSwitch -> Stream.of(false, true).flatMap(newTerms -> Stream.of(true, false)
                        .map(readable -> Arguments.of(registration, killSwitch, newTerms, readable)))));
    }

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    @ParameterizedTest(name = "registration {0}, kill switch {1}, new terms {2}, standing readable {3}")
    @MethodSource("everyCombination")
    void theWalletIsReadAndTheMoneyLeaves(String registration, boolean killSwitch, boolean newTerms, boolean readable)
            throws Exception {
        OpsPerson person = activePerson();
        deposit(person, 2_000_000_000L);
        switch (registration) {
            case "PENDING" -> TestStandings.makePending(jdbc, person.userId());
            case "REFUSED" -> TestStandings.makeRefused(jdbc, person.tenantId(), person.userId());
            default -> {}
        }
        if (killSwitch) {
            jdbc.sql("update real_kill_switch set active = true, activated_at = now(), activated_by = :a, reason ="
                            + " 'synthetic', version = version + 1, updated_at = now()")
                    .param("a", UUID.randomUUID())
                    .update();
        }
        if (newTerms) {
            connect(OWNER)
                    .sql("delete from terms_acceptance where user_id = :u")
                    .param("u", person.userId())
                    .update();
        }
        TestStandings.block(jdbc, person.tenantId(), person.userId());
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
        for (String read : new String[] {"/withdrawals", "/withdrawals/" + id}) {
            assertThat(call(person.person(), get("/api/v1/real/bot-wallet" + read))
                            .getStatus())
                    .as(read)
                    .isEqualTo(200);
        }
        // The rest of the REAL is closed for the same person, by the first gate that answers.
        assertThat(body(call(person.person(), get("/api/v1/real/pnl")))
                        .get("code")
                        .asText())
                .isEqualTo(
                        newTerms
                                ? "TERMS_REACCEPTANCE_REQUIRED"
                                : readable ? "ACCOUNT_BLOCKED" : "SERVICE_UNAVAILABLE");
    }
}
