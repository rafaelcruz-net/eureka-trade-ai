package com.memetrade.identity.domain.standing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStanding.RefusalReason;
import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * 261229-cadastro-usuario U4, Step 3, written before the code (BR3.1, BR3.2, BR3.3; SD-1): the one rule of the standing
 * of an account, as a table, and what each state lets a bot and a person do.
 */
class AccountStandingRuleTest {

    @ParameterizedTest(name = "{0}, blocked {1}, registered {2}, refusal {3} -> {4}, {5}")
    @CsvSource({
        "BETA_USER, false, true,  ,           ACTIVE,               ",
        "BETA_USER, false, false, ,           REGISTRATION_PENDING, ",
        "BETA_USER, false, false, UNDERAGE,   REGISTRATION_REFUSED, UNDERAGE",
        "BETA_USER, false, false, CPF_IN_USE, REGISTRATION_REFUSED, NOT_ACCEPTED",
        // A registration always wins over a mark an earlier version may have left.
        "BETA_USER, false, true,  CPF_IN_USE, ACTIVE,               ",
        // U7 (BR3.1): the block wins over everything a guest has or lacks, and never carries a reason.
        "BETA_USER, true,  true,  ,           BLOCKED,              ",
        "BETA_USER, true,  false, ,           BLOCKED,              ",
        "BETA_USER, true,  false, UNDERAGE,   BLOCKED,              ",
        "BETA_USER, true,  false, CPF_IN_USE, BLOCKED,              ",
        "BETA_USER, true,  true,  CPF_IN_USE, BLOCKED,              ",
        "ADMIN,     false, false, ,           ACTIVE,               ",
        "ADMIN,     false, false, UNDERAGE,   ACTIVE,               ",
        "ADMIN,     true,  false, ,           ACTIVE,               ",
    })
    void theStandingComesFromTheAccountTheBlockTheRegistrationAndTheRefusal(
            Role role,
            boolean blocked,
            boolean registered,
            RegistrationRefusal refusal,
            State state,
            RefusalReason reason) {
        AccountStanding standing =
                StandingRule.of(new AccountFacts(role, true, blocked, registered, Optional.ofNullable(refusal)));

        assertThat(standing.state()).isEqualTo(state);
        assertThat(standing.refusalReason()).isEqualTo(Optional.ofNullable(reason));
    }

    @ParameterizedTest(name = "blocked {0}")
    @ValueSource(booleans = {false, true})
    void anAccountOutOfUseHasNoStandingAtAll(boolean blocked) {
        assertThatThrownBy(
                        () -> StandingRule.of(new AccountFacts(Role.BETA_USER, false, blocked, true, Optional.empty())))
                .isInstanceOf(AccountStandingUnavailable.class);
    }

    @ParameterizedTest(name = "{0}: bots buy {1}, the person signs a buy {2}")
    @CsvSource({
        "ACTIVE,               true,  true",
        "REGISTRATION_PENDING, true,  false",
        "REGISTRATION_REFUSED, false, false",
        "BLOCKED,              false, false",
    })
    void eachStateSaysWhoMayBuy(State state, boolean botsMayBuy, boolean personMaySignBuy) {
        AccountStanding standing = new AccountStanding(
                state, state == State.REGISTRATION_REFUSED ? Optional.of(RefusalReason.UNDERAGE) : Optional.empty());

        assertThat(standing.botsMayBuy()).isEqualTo(botsMayBuy);
        assertThat(standing.personMaySignBuy()).isEqualTo(personMaySignBuy);
    }

    /** BR3.3: nothing a person reads says that a CPF exists in another account. */
    @Test
    void theReasonOfAPersonNeverNamesTheCpf() {
        assertThat(Arrays.stream(RefusalReason.values()).map(Enum::name)).containsExactly("UNDERAGE", "NOT_ACCEPTED");
    }
}
