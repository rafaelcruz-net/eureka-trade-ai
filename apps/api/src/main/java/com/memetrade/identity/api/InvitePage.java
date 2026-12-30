package com.memetrade.identity.api;

import java.util.List;

/**
 * One page of the invitation list (C17 {@code Page<Invite>}); {@code nextCursor} is {@code null} on the last page.
 *
 * @param registrationRequired whether the registration is on, so an invitation needs an e-mail (261229-cadastro-usuario
 *     U2 BR4.3)
 */
public record InvitePage(List<InviteView> items, String nextCursor, boolean registrationRequired) {

    public InvitePage {
        items = List.copyOf(items);
    }
}
