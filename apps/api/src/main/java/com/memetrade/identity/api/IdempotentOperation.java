package com.memetrade.identity.api;

/**
 * State-changing operations that take an {@code Idempotency-Key}, with how their response is kept (BR1.10,
 * reliability-design.md Q6).
 */
public enum IdempotentOperation {
    /** Login challenge: kept only until the issued challenge expires; after that the same key issues a new one. */
    AUTH_CHALLENGE("auth.challenge", Retention.UNTIL_RESULT_EXPIRES),
    /** Login verification: never stored; the single-use nonce already guarantees a single session. */
    AUTH_VERIFY("auth.verify", Retention.NOT_STORED),
    /** Logout and every other state-changing route: default retention (24 hours). */
    AUTH_LOGOUT("auth.logout", Retention.DEFAULT),
    /**
     * U3 (NFR6.3, BR1.8): issuance of an invitation. The stored response is the invitation WITHOUT its code; the code
     * reaches the administrator only in the first, non-replayed answer.
     */
    ADMIN_INVITE_ISSUE("admin.invite.issue", Retention.DEFAULT),
    /** U3 (BR1.4, NFR4.5): revocation of an invitation. */
    ADMIN_INVITE_REVOKE("admin.invite.revoke", Retention.DEFAULT),
    /** U7 (BR2.6): initial virtual balance of a bot, called by U5 inside the activation transaction. */
    PAPER_FUND("paper.fund", Retention.DEFAULT),
    /** U7 (BR5.1): closing of the positions of a bot, called by U5 inside the closing transaction. */
    PAPER_CLOSE_POSITIONS("paper.close-positions", Retention.DEFAULT),
    /**
     * U7 (BR8.3): "check now" of the reconciliation, {@code POST /api/v1/reconciliation/run}. Added beyond the plan
     * because every POST takes an Idempotency-Key and project.md asks for the common mechanism in every new Unit.
     */
    RECONCILIATION_RUN("pnl.reconciliation.run", Retention.DEFAULT),
    /** U5 (BR1.1): creation of a bot draft, {@code POST /api/v1/bots}. */
    BOT_CREATE("bots.create", Retention.DEFAULT),
    /** U5 (BR1.1): one accepted step of the wizard, {@code PUT /api/v1/bots/{botId}/draft}. */
    BOT_DRAFT_SAVE("bots.draft-save", Retention.DEFAULT),
    /** U5 (BR2.2, AC4.3.3): start; the same key gives one transition and one BOT_STARTED event. */
    BOT_START("bots.start", Retention.DEFAULT),
    /** U5 (BR2.3, AC4.8.3): pause by the owner. */
    BOT_PAUSE("bots.pause", Retention.DEFAULT),
    /** U5 (BR2.4): resume by the owner. */
    BOT_RESUME("bots.resume", Retention.DEFAULT),
    /** U5 (BR2.7): stop with the closing of the positions. */
    BOT_STOP("bots.stop", Retention.DEFAULT),
    /** U5 (BR5.1): a new version of the limits. */
    BOT_LIMITS("bots.limits", Retention.DEFAULT),
    /** 261201-bot-delete-discovery U1 (BR4.3, SD-4): {@code PUT /api/v1/bots/{botId}/selection}. */
    BOT_SELECTION_CHANGE("bots.selection-change", Retention.DEFAULT),
    /**
     * 261201-bot-delete-discovery U2 (BR1.7): {@code DELETE /api/v1/bots/{botId}}; only a 200 (MARKED or HARD_DELETED)
     * is stored, a 404 or 409 never is.
     */
    BOT_DELETE("bots.delete", Retention.DEFAULT),
    /** 261201-bot-delete-discovery U2 (BR1.7, BR3.2): {@code POST /api/v1/bots/{botId}/deletion/undo}. */
    BOT_DELETION_UNDO("bots.deletion-undo", Retention.DEFAULT),
    /**
     * 261201-bot-delete-discovery U4 (BR1.4): {@code POST /api/v1/bots/{botId}/position-close-requests}; only a 202 is
     * stored, a 404, 409 or 503 never is.
     */
    BOT_POSITION_CLOSE("bots.position-close", Retention.DEFAULT),
    /** U8 (BR1.1): administrator challenge, kept only until it expires, like the guest one. */
    ADMIN_AUTH_CHALLENGE("admin.auth.challenge", Retention.UNTIL_RESULT_EXPIRES),
    /** U8 (BR1.2): administrator verification, never stored; the single-use nonce guarantees one session. */
    ADMIN_AUTH_VERIFY("admin.auth.verify", Retention.NOT_STORED),
    /** U8 (BR1.6): administrator logout. */
    ADMIN_AUTH_LOGOUT("admin.auth.logout", Retention.DEFAULT),
    /** U8 (BR2.4, R-03 of the NFR Design): change of the kill switch; the same key gives the same answer. */
    ADMIN_KILL_SWITCH("admin.kill-switch", Retention.DEFAULT),
    /**
     * 261201-bot-delete-discovery U5 (BR1.8; security-design.md SD-3): a new version of the default filter by the
     * administrator, {@code POST /api/v1/admin/discovery/default-filter/versions}; only a 201 is stored, every refusal
     * (409 or 422) and every 503 rolls the key back with the action.
     */
    ADMIN_DEFAULT_FILTER_VERSION("admin.discovery.default-filter-version", Retention.DEFAULT),
    /** U8 (BR6.4): a comment of a guest; only a 201 is stored, 400 and 429 never are. */
    FEEDBACK_SUBMIT("feedback.submit", Retention.DEFAULT),
    /** u3-reacceptance (BR3.5, L2): acceptance of the current terms, {@code POST /api/v1/terms/acceptances}. */
    TERMS_ACCEPT("terms.accept", Retention.DEFAULT),
    /**
     * u4-data-requests (NFR2.4, P1): a request of the person, {@code POST /api/v1/privacy/requests}; a 400, 409 or
     * 429 is never stored, so a 429 does not consume the key.
     */
    DATA_REQUEST_CREATE("privacy.request.create", Retention.DEFAULT),
    /** u4-data-requests (P2): an EMAIL request registered by the administrator. */
    DATA_REQUEST_REGISTER_EMAIL("privacy.request.register-email", Retention.DEFAULT),
    /** u4-data-requests (P2, BR4.5): a transition by the administrator. */
    DATA_REQUEST_TRANSITION("privacy.request.transition", Retention.DEFAULT),
    /** u4-data-requests (P2, BR4.11): start of the signature verification. */
    DATA_REQUEST_VERIFICATION_START("privacy.request.verification-start", Retention.DEFAULT),
    /** u4-data-requests (P2, BR4.12): confirmation of the signature; a 422 is never stored. */
    DATA_REQUEST_VERIFICATION_CONFIRM("privacy.request.verification-confirm", Retention.DEFAULT),
    /** u4-data-requests (P2, BR4.17): the reply was sent to the contact of an EMAIL request. */
    DATA_REQUEST_REPLY_SENT("privacy.request.reply-sent", Retention.DEFAULT),
    /**
     * u5-anonymization (P2, BR5.5, NFR5.4): the anonymization of the account of a DELETION request; a 409, 422 or 5xx is
     * never stored, so the same key may be repeated after a 503 LOCK_TIMEOUT.
     */
    DATA_REQUEST_ANONYMIZE("privacy.request.anonymize", Retention.DEFAULT),
    /** 261113-trading-real-bot (BR4.8): a withdrawal; the same key and content return the same withdrawal. */
    REAL_WITHDRAWAL("real.withdrawal", Retention.DEFAULT),
    /** 261113-trading-real-bot: activation of the bot wallet (the challenge also guards it). */
    REAL_ACTIVATION("real.activation", Retention.DEFAULT),
    /** 261113-trading-real-bot: preferences, pause and resume of the REAL. */
    REAL_PREFERENCES("real.preferences", Retention.DEFAULT),
    /** 261113-trading-real-bot U4 (R3, review Major 2): change of the operation mode. */
    REAL_MODE("real.mode", Retention.DEFAULT),
    /** U4 (R3): the transaction signed by the main wallet in the SIGNED mode. */
    REAL_SIGNING_SUBMIT("real.signing.submit", Retention.DEFAULT),
    /** U4 (R3): the person refuses to sign. */
    REAL_SIGNING_REJECT("real.signing.reject", Retention.DEFAULT),
    /** U4 (R3): "vender tudo e sacar". */
    REAL_LIQUIDATION("real.liquidation", Retention.DEFAULT),
    /** 261113-trading-real-bot U5 (R4, BR7.2): the release of a person by the administrator. */
    REAL_ADMIN_RELEASE("real.admin.release", Retention.DEFAULT),
    /** U5 (R4, BR1.6): the revocation of a person. */
    REAL_ADMIN_REVOKE("real.admin.revoke", Retention.DEFAULT),
    /** U5 (R4, BR4.1): the cap lowered by the administrator. */
    REAL_ADMIN_CAP("real.admin.cap", Retention.DEFAULT),
    /** U5 (R4, BR4.2): a token blocked or unblocked. */
    REAL_ADMIN_TOKEN_BLOCK("real.admin.token-block", Retention.DEFAULT),
    /** U5 (R4, BR3.1, BR3.2): the kill switch REAL switched on or off. */
    REAL_ADMIN_KILL_SWITCH("real.admin.kill-switch", Retention.DEFAULT),
    /** U5 (R4, BR2.3): the compensation of a divergence. */
    REAL_ADMIN_COMPENSATE("real.admin.compensate", Retention.DEFAULT),
    /** U5 (R4, BR2.5): the confirmation of a restore. */
    REAL_ADMIN_RESTORE("real.admin.restore", Retention.DEFAULT),
    /** 261113-trading-real-bot U7 (R5, BR4.4): the creation of a conditional exit; the same key gives the same one. */
    REAL_CONDITIONAL_CREATE("real.conditional.create", Retention.DEFAULT),
    /** U7 (R5): the authorization of the main wallet for a conditional. */
    REAL_CONDITIONAL_SIGN("real.conditional.sign", Retention.DEFAULT),
    /** U7 (R5, S48): the cancellation of a conditional by the person. */
    REAL_CONDITIONAL_CANCEL("real.conditional.cancel", Retention.DEFAULT),
    /**
     * 261221-site-comercial U3 (BR2.5): a request for an invite becomes an invitation. The stored response is the
     * invitation without its code and without the e-mail; a refusal is never stored.
     */
    ADMIN_WAITLIST_INVITE("admin.waitlist.invite", Retention.DEFAULT),
    /** 261221-site-comercial U3 (BR3.2): a request for an invite deleted by hand; a 404 is never stored. */
    ADMIN_WAITLIST_DELETE("admin.waitlist.delete", Retention.DEFAULT),
    /**
     * 261229-cadastro-usuario U4 (BR1.4): the registration of a person who already has an account. The stored answer is
     * empty and the digest of the body has a key; a refusal is never stored.
     */
    REGISTRATION_COMPLETE("registration.complete", Retention.DEFAULT),
    /** 261229-cadastro-usuario U6 (BR2.1): the person changes the own registration; same rules as the completion. */
    REGISTRATION_CHANGE("registration.change", Retention.DEFAULT),
    /** 261229-cadastro-usuario U6 (BR2.1): an administrator corrects the registration of a person; same rules. */
    REGISTRATION_CORRECT("admin.registration.correct", Retention.DEFAULT),
    /**
     * 261229-cadastro-usuario U7 (BR1.6): an administrator blocks an account. The stored answer is empty, the digest of
     * the body has a key, and a repetition answers the same whatever happened after it; a refusal is never stored.
     */
    ADMIN_ACCOUNT_BLOCK("admin.account.block", Retention.DEFAULT),
    /** 261229-cadastro-usuario U7 (BR2.2): an administrator takes the block away; same rules. */
    ADMIN_ACCOUNT_UNBLOCK("admin.account.unblock", Retention.DEFAULT);

    public enum Retention {
        DEFAULT,
        UNTIL_RESULT_EXPIRES,
        NOT_STORED
    }

    private final String operationName;
    private final Retention retention;

    IdempotentOperation(String operationName, Retention retention) {
        this.operationName = operationName;
        this.retention = retention;
    }

    public String operationName() {
        return operationName;
    }

    public Retention retention() {
        return retention;
    }
}
