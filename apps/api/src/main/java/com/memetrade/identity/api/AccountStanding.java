package com.memetrade.identity.api;

import java.util.Objects;
import java.util.Optional;

/**
 * The standing of an account (261229-cadastro-usuario U4, BR3.1, C2, C9) and what it lets a bot and a person do.
 *
 * @param refusalReason only in {@link State#REGISTRATION_REFUSED}, in the words a person may read
 */
public record AccountStanding(State state, Optional<RefusalReason> refusalReason) {

    public static final AccountStanding ACTIVE = new AccountStanding(State.ACTIVE, Optional.empty());

    /** By an administrator; why is never told, neither here nor to the person (U7, BR1.4). */
    public static final AccountStanding BLOCKED = new AccountStanding(State.BLOCKED, Optional.empty());

    public enum State {
        ACTIVE,
        REGISTRATION_PENDING,
        REGISTRATION_REFUSED,
        BLOCKED
    }

    /** BR3.3: {@link #NOT_ACCEPTED} is the neutral text; it never says that a CPF has an account. */
    public enum RefusalReason {
        UNDERAGE,
        NOT_ACCEPTED
    }

    public AccountStanding {
        Objects.requireNonNull(state, "state");
        if (refusalReason.isPresent() != (state == State.REGISTRATION_REFUSED)) {
            throw new IllegalArgumentException("Only a refused registration has a reason");
        }
    }

    /** BR5.1, BR5.2: a pending registration does not stop the bots; a refusal and a block do. */
    public boolean botsMayBuy() {
        return state == State.ACTIVE || state == State.REGISTRATION_PENDING;
    }

    /** BR5.5: the person signs a buy only with an active account. */
    public boolean personMaySignBuy() {
        return state == State.ACTIVE;
    }
}
