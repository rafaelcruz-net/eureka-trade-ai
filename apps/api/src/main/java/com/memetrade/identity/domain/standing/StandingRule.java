package com.memetrade.identity.domain.standing;

import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStanding.RefusalReason;
import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import java.util.Optional;

/** BR3.1, the only copy of the rule: administrator, block, registration, refusal, and otherwise pending. */
public final class StandingRule {

    private StandingRule() {}

    public static AccountStanding of(AccountFacts account) {
        if (!account.inUse()) {
            throw new AccountStandingUnavailable("The account is out of use");
        }
        // Only the guest has a registration or a block. The other role is not named here: only the administrative rule
        // decides on it.
        if (account.role() != Role.BETA_USER) {
            return AccountStanding.ACTIVE;
        }
        if (account.blocked()) {
            return AccountStanding.BLOCKED;
        }
        if (account.registered()) {
            return AccountStanding.ACTIVE;
        }
        return account.refusal()
                .map(refusal -> new AccountStanding(State.REGISTRATION_REFUSED, Optional.of(forThePerson(refusal))))
                .orElseGet(() -> new AccountStanding(State.REGISTRATION_PENDING, Optional.empty()));
    }

    /** BR3.3: the only place that turns the stored reason into the one a person reads. */
    private static RefusalReason forThePerson(RegistrationRefusal refusal) {
        return switch (refusal) {
            case UNDERAGE -> RefusalReason.UNDERAGE;
            case CPF_IN_USE -> RefusalReason.NOT_ACCEPTED;
        };
    }
}
