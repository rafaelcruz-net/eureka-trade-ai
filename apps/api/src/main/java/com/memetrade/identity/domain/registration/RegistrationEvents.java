package com.memetrade.identity.domain.registration;

/**
 * What the registration counts (261229-cadastro-usuario BR6.3, OD-1). The implementation keeps counters without any
 * value, person or tenant.
 */
public interface RegistrationEvents {

    /** The closed list of reasons of a refused registration, in the check and in the creation. */
    enum Refusal {
        VALIDATION,
        UNDERAGE,
        EMAIL_MISMATCH,
        CPF_IN_USE
    }

    /** An account was created by invitation with its registration; called only after the commit. */
    void completedByInvitation();

    /** A person who already had an account completed the registration; called only after the commit (U4). */
    void completedByExistingAccount();

    void refused(Refusal reason);

    /** A stored CPF failed its authentication (BR3.1). */
    void cpfUnreadable();
}
