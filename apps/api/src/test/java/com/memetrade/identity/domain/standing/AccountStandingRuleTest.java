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

/**
 * 261229-cadastro-usuario U4, Step 3, written before the code (BR3.1, BR3.2, BR3.3; SD-1): the one rule of the standing
 * of an account, as a table, and what each state lets a bot and a person do.
 */
class AccountStandingRuleTest {

    @ParameterizedTest(name = "{0}, registered {1}, refusal {2} -> {3}, {4}")
    @CsvSource({
        "BETA_USER, true,  ,           ACTIVE,               ",
        "BETA_USER, false, ,           REGISTRATION_PENDING, ",
        "BETA_USER, false, UNDERAGE,   REGISTRATION_REFUSED, UNDERAGE",
        "BETA_USER, false, CPF_IN_USE, REGISTRATION_REFUSED, NOT_ACCEPTED",
        // A registration always wins over a mark an earlier version may have left.
        "BETA_USER, true,  CPF_IN_USE, ACTIVE,               ",
        "ADMIN,     false, ,           ACTIVE,               ",
        "ADMIN,     false, UNDERAGE,   ACTIVE,               ",
    })
    void theStandingComesFromTheAccountTheRegistrationAndTheRefusal(
            Role role, boolean registered, RegistrationRefusal refusal, State state, RefusalReason reason) {
        AccountStanding standing =
                StandingRule.of(new AccountFacts(role, true, registered, Optional.ofNullable(refusal)));

        assertThat(standing.state()).isEqualTo(state);
        assertThat(standing.refusalReason()).isEqualTo(Optional.ofNullable(reason));
    }

    @Test
    void anAccountOutOfUseHasNoStandingAtAll() {
        assertThatThrownBy(() -> StandingRule.of(new AccountFacts(Role.BETA_USER, false, true, Optional.empty())))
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
