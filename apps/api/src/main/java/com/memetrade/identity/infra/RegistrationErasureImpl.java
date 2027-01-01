package com.memetrade.identity.infra;

import com.memetrade.identity.api.RegistrationErasure;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.registration.RefusalStore;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.standing.AccountBlockStore;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link RegistrationErasure} over the tables of the identity module that hold what a person
 * typed, why it was refused or why it was blocked. It exists with the registration on or off: turning it off never keeps
 * what is already stored out of the reach of a deletion.
 */
@Component
public class RegistrationErasureImpl implements RegistrationErasure {

    private final RegistrationStore registrations;
    private final RefusalStore refusals;
    private final InviteRepository invites;
    private final AccountBlockStore blocks;

    public RegistrationErasureImpl(
            RegistrationStore registrations,
            RefusalStore refusals,
            InviteRepository invites,
            AccountBlockStore blocks) {
        this.registrations = registrations;
        this.refusals = refusals;
        this.invites = invites;
        this.blocks = blocks;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void eraseRegistration(UUID tenantId, UUID userId) {
        registrations.erase(tenantId, userId);
        refusals.erase(tenantId, userId);
        invites.eraseEmailUsedBy(tenantId, userId);
        blocks.erase(tenantId, userId);
    }
}
