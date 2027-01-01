package com.memetrade.bots.api;

import java.util.UUID;

/**
 * The bots of an account whose block an administrator takes away (261229-cadastro-usuario U7, C10; BR2.4): they stay
 * paused until the person resumes each one.
 */
public interface AccountBotRelease {

    /**
     * Adds {@link PauseReason#ADMIN_RELEASED} to every ACTIVE and PAUSED bot of the person, PAPER and REAL, keeping the
     * other reasons, with one event each; a bot in any other state does not change. It runs only inside the transaction
     * of the caller, who already holds the account, and locks the owner row and then the bots.
     *
     * @return how many bots changed; 0 for a person who never created one
     */
    int pauseForRelease(UUID tenantId, UUID userId);
}
