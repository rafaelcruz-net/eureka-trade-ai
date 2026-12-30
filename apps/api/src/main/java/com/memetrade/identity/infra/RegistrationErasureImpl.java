package com.memetrade.identity.infra;

import com.memetrade.identity.api.RegistrationErasure;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.registration.RegistrationStore;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link RegistrationErasure} over the two tables of the identity module that hold what a person typed. It exists with
 * the registration on or off: turning it off never keeps a registration already stored out of the reach of a deletion.
 */
@Component
public class RegistrationErasureImpl implements RegistrationErasure {

    private final RegistrationStore registrations;
    private final InviteRepository invites;

    public RegistrationErasureImpl(RegistrationStore registrations, InviteRepository invites) {
        this.registrations = registrations;
        this.invites = invites;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void eraseRegistration(UUID tenantId, UUID userId) {
        registrations.erase(tenantId, userId);
        invites.eraseEmailUsedBy(tenantId, userId);
    }
}
