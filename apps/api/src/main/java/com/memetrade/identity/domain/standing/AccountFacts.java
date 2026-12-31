package com.memetrade.identity.domain.standing;

import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import java.util.Optional;

/** What the database says of an account, all {@link StandingRule} needs (261229-cadastro-usuario U4, SD-1). */
public record AccountFacts(Role role, boolean inUse, boolean registered, Optional<RegistrationRefusal> refusal) {}
