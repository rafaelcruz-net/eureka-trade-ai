package com.memetrade.identity.domain.standing;

import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import java.util.Optional;

/**
 * What the database says of an account, all {@link StandingRule} needs (261229-cadastro-usuario U4, SD-1; U7, SD-3).
 *
 * @param registered with the registration off nothing is missing, so it is true for every account
 */
public record AccountFacts(
        Role role, boolean inUse, boolean blocked, boolean registered, Optional<RegistrationRefusal> refusal) {}
