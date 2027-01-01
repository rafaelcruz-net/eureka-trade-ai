package com.memetrade.audit.api;

/** Audited actions of U1 (BR4.2) and U2. Later Units add their own names without changing the publisher. */
public final class AuditActions {

    /** U2 (BR2.5): every successful query of the trail by an administrator. */
    public static final String AUDIT_QUERIED = "AUDIT_QUERIED";

    /** U2 (BR3.3): every run of the retention purge, completed or stopped. */
    public static final String AUDIT_RETENTION_PURGED = "AUDIT_RETENTION_PURGED";

    /** U1: a login verified by the wallet signature opened a session. */
    public static final String LOGIN_SUCCEEDED = "LOGIN_SUCCEEDED";

    /** U1: a login verification was refused (expired or reused nonce, bad signature, unknown account). */
    public static final String LOGIN_REJECTED = "LOGIN_REJECTED";

    /** U1: a session was closed by its owner. */
    public static final String LOGOUT = "LOGOUT";

    /** U1/U2 (BR2.1): a request was refused with 403; one event per refusal, never aggregated (ADR-0003). */
    public static final String REQUEST_FORBIDDEN = "REQUEST_FORBIDDEN";

    /** U1: a request named a resource of another tenant. */
    public static final String TENANT_MISMATCH = "TENANT_MISMATCH";

    /** U1: a refresh token already used was presented again; the session family is revoked. */
    public static final String SESSION_REFRESH_REUSED = "SESSION_REFRESH_REUSED";

    /** U4 (BR4.2): an administrator activated a weight version of the risk indicator; details carry both versions. */
    public static final String RISK_WEIGHTS_ACTIVATED = "RISK_WEIGHTS_ACTIVATED";

    /** U3 (BR1.1): an administrator issued an invitation; target {@code invite:<id>}, never the code. */
    public static final String INVITE_ISSUED = "INVITE_ISSUED";

    /** U3 (BR1.4): an administrator revoked a pending invitation; a repeated revocation writes nothing. */
    public static final String INVITE_REVOKED = "INVITE_REVOKED";

    /** U3 (BR3.5): an account was created with an invitation; details carry the terms version and acceptance time. */
    public static final String ACCOUNT_CREATED = "ACCOUNT_CREATED";

    /** U7 (BR2.6): the initial virtual balance of a bot was recorded; target {@code bot:<botId>}. */
    public static final String PAPER_ACCOUNT_FUNDED = "PAPER_ACCOUNT_FUNDED";

    /** U7 (F2): a PAPER order was filled, totally or partially; target {@code order:<orderId>}. */
    public static final String PAPER_ORDER_FILLED = "PAPER_ORDER_FILLED";

    /** U7 (F2): a PAPER order was recorded without a fill; details carry the reason, never values. */
    public static final String PAPER_ORDER_NOT_FILLED = "PAPER_ORDER_NOT_FILLED";

    /** U7 (BR5.2): a position waits for a reliable price to be closed. */
    public static final String POSITION_CLOSE_PENDING = "POSITION_CLOSE_PENDING";

    /** U7 (BR5.3): the pending close was completed once by the job, actor {@code system}. */
    public static final String POSITION_CLOSE_COMPLETED = "POSITION_CLOSE_COMPLETED";

    /**
     * 261121-paper-real-unico U2 (BR1.4, C13, NFR3.9): a confirmation tried to record another slot for a signature that
     * already had one; the first slot stays. Actor {@code system}, target {@code real-entry-slot}; details
     * {@code recordedSlot}, {@code refusedSlot}, {@code writer}, {@code txSignatureAbbrev} and {@code txSignatureHmac},
     * never the full signature.
     */
    public static final String REAL_SLOT_CONFLICT = "REAL_SLOT_CONFLICT";

    /**
     * 261121-paper-real-unico U2 (BR8.7, BR3.4, ENT-214, NFR3.15): the P&L REAL of a person did not reconcile with the
     * ledger (or an order named a bot outside the person's directory). Actor the person, target {@code real-pnl};
     * details {@code window}, {@code checks}, {@code diff.<check>} in lamports and {@code fingerprint}; never an address,
     * a signature nor a mint. Written at most once per hour per person and fingerprint (RateLimitedAuditPublisher).
     */
    public static final String REAL_PNL_RECONCILIATION_MISMATCH = "REAL_PNL_RECONCILIATION_MISMATCH";

    /**
     * 261121-paper-real-unico U3 (BR5.2, D-NFR1, NFR3.13): the comparison of C6 was asked for two bots of the person with
     * different strategies (422 {@code TEMPLATE_MISMATCH}). Actor the person, target {@code pnl-compare}; details
     * {@code route}, {@code side}, {@code botIds} and {@code fingerprint}; never a name, a strategy, a value nor an
     * address. Written at most once per hour per person (RateLimitedAuditPublisher).
     */
    public static final String PNL_COMPARE_TEMPLATE_MISMATCH = "PNL_COMPARE_TEMPLATE_MISMATCH";

    /** U7 (BR4.2): a ledger entry was corrected by a compensating entry. */
    public static final String LEDGER_ENTRY_COMPENSATED = "LEDGER_ENTRY_COMPENSATED";

    /**
     * U6 (BR3.5): the barrier refused an order; actor {@code system}, target {@code bot:<botId>}, details rejectionId,
     * decisionId, reasons, pauseTriggers and limitsVersion. One per rejection; an approval publishes nothing.
     */
    public static final String ORDER_REJECTED = "ORDER_REJECTED";

    /** U5 (NFR9.4): a bot draft was created; target {@code bot:<botId>}. */
    public static final String BOT_CREATED = "BOT_CREATED";

    /**
     * 261121-paper-real-unico U1 (BR2.4, NFR3.5): a REAL bot creation refused with 409 REAL_NOT_ELIGIBLE; target
     * {@code bot-creation}, details {@code reason} and {@code market}. Written after the rollback of the command.
     */
    public static final String BOT_REAL_CREATION_REFUSED = "BOT_REAL_CREATION_REFUSED";

    /** U5 (BR2.2): the bot became ACTIVE (and was funded on its first activation). */
    public static final String BOT_STARTED = "BOT_STARTED";

    /** U5 (BR2.3, BR3.4, BR7.1): a pause reason was added; details carry the reason (PERSON, DAILY_LOSS, ...). */
    public static final String BOT_PAUSED = "BOT_PAUSED";

    /** U5 (BR2.4, BR2.6): the bot returned to ACTIVE, by its owner or at UTC midnight (actor system). */
    public static final String BOT_RESUMED = "BOT_RESUMED";

    /** U5 (BR2.6): the UTC midnight removed the daily loss reason; actor system. */
    public static final String BOT_DAILY_LOSS_CLEARED = "BOT_DAILY_LOSS_CLEARED";

    /** U5 (BR5.1): a new limits version; details carry the version numbers, never amounts of other people. */
    public static final String BOT_LIMITS_CHANGED = "BOT_LIMITS_CHANGED";
    /** 261201-bot-delete-discovery U1 (SD-4): the selection of a bot changed (kind, rules or mints). */
    public static final String BOT_SELECTION_CHANGED = "BOT_SELECTION_CHANGED";

    /**
     * 261201-bot-delete-discovery U2 (BR2.7, NFR3.6): a bot was marked as deleted; target {@code bot:<botId>}, details
     * {@code market}, {@code stateBeforeDeletion}, {@code deletedAt} and {@code undoDeadline}; in the transaction of
     * the mark, never limited.
     */
    public static final String BOT_DELETED = "BOT_DELETED";

    /**
     * 261201-bot-delete-discovery U2 (BR1.3, BR2.7): a draft that never operated was really deleted; details
     * {@code market} and {@code stateBeforeDeletion}.
     */
    public static final String BOT_HARD_DELETED = "BOT_HARD_DELETED";

    /**
     * 261201-bot-delete-discovery U2 (BR3.3): the deletion of a bot was undone within the window; details
     * {@code market} and {@code deletedAt}.
     */
    public static final String BOT_DELETION_UNDONE = "BOT_DELETION_UNDONE";

    /**
     * 261201-bot-delete-discovery U2 (BR1.6, NFR3.8): a deletion refused (409); written after the rollback, at most once
     * per hour per person, bot and reason; details {@code market}, {@code state}, {@code reason} and
     * {@code fingerprint}.
     */
    public static final String BOT_DELETE_REFUSED = "BOT_DELETE_REFUSED";

    /**
     * 261201-bot-delete-discovery U2 (BR3.1, BR1.6): an undo after the window (409 UNDO_WINDOW_EXPIRED); same rules as
     * {@link #BOT_DELETE_REFUSED}.
     */
    public static final String BOT_UNDO_REFUSED = "BOT_UNDO_REFUSED";

    /**
     * 261201-bot-delete-discovery U4 (BR4.3, SD-4, NFR3.10): a close request of a REAL bot refused (409); same rules as
     * {@link #BOT_DELETE_REFUSED}: after the rollback, at most once per hour per person, bot and reason.
     */
    public static final String REAL_CLOSE_REQUEST_REFUSED = "REAL_CLOSE_REQUEST_REFUSED";

    /**
     * 261201-bot-delete-discovery U3 (BR1.3, BR1.8, NFR3.6): a REAL bot in discovery was accepted by its owner; target
     * {@code bot:<botId>}, details {@code origin} (WIZARD_VALIDATE or EDIT_SELECTION) only; in the transaction of the
     * command, never limited.
     */
    public static final String REAL_DISCOVERY_ACCEPTED = "REAL_DISCOVERY_ACCEPTED";

    /**
     * 261201-bot-delete-discovery U3 (BR1.8, NFR3.7, NFR3.8): a validation, edit or activation of a REAL bot in
     * discovery refused without the acceptance (422); written after the rollback, at most once per hour per person, bot
     * and route; details {@code route} and {@code fingerprint}.
     */
    public static final String REAL_DISCOVERY_ACCEPTANCE_MISSING = "REAL_DISCOVERY_ACCEPTANCE_MISSING";

    /**
     * 261201-bot-delete-discovery U4 (SD-4, NFR3.9): the person asked to close the REAL positions of a stopped bot;
     * target {@code bot:<botId>}, details {@code requestId} and {@code items} (a count, never a mint nor a quantity), in
     * the transaction of the request.
     */
    public static final String REAL_CLOSE_REQUESTED = "REAL_CLOSE_REQUESTED";

    /**
     * 261201-bot-delete-discovery U4 (RD-2, SD-4, NFR3.9): a close request ended; target
     * {@code real-close-request:<requestId>}, actor system, details {@code botId}, {@code result} and the counts by
     * situation; written once per request, with its receipt.
     */
    public static final String REAL_CLOSE_FINISHED = "REAL_CLOSE_FINISHED";

    /** U5 (BR2.7, BR2.8): the bot is STOPPED (by its owner, or by the closing check with actor system). */
    public static final String BOT_STOPPED = "BOT_STOPPED";

    /** U5 (BR2.7): the stop left positions without a reliable price; the bot waits in CLOSING_PENDING. */
    public static final String BOT_CLOSING_PENDING = "BOT_CLOSING_PENDING";

    /** U5 (BR7.2): the kill switch was switched off; SYSTEM became ADMIN_RELEASED on this bot; actor system. */
    public static final String BOT_SYSTEM_PAUSE_LIFTED = "BOT_SYSTEM_PAUSE_LIFTED";

    /**
     * u2-retention (BR2.7, NFR8.4): one run of the daily login challenge purge; actor {@code system}, no tenant,
     * details with the counts only ({@code deleted}, {@code batches}, {@code result}).
     */
    public static final String LOGIN_CHALLENGES_PURGED = "LOGIN_CHALLENGES_PURGED";

    /**
     * u2-retention (BR2.7, NFR8.4): one run of the daily session purge; actor {@code system}, no tenant, details with
     * the counts only ({@code deleted}, {@code digestsDeleted}, {@code batches}, {@code result}).
     */
    public static final String SESSIONS_PURGED = "SESSIONS_PURGED";

    /**
     * u3-reacceptance (BR3.4, NFR8.2, J6): a person accepted a version of the terms without an invitation; actor the
     * person, target {@code terms:<version>}, details {@code version} and {@code source} only (never the wallet).
     * Published only when the acceptance was inserted; a repeated acceptance publishes nothing.
     */
    public static final String TERMS_ACCEPTED = "TERMS_ACCEPTED";

    /**
     * u4-data-requests (BR4.6, NFR8.4, J6): a data subject request was created by the person (ACCOUNT) or registered by
     * the administrator (EMAIL). Target the linked account ({@code user:<id>}) or the request
     * ({@code data-request:<id>}); details {@code requestId}, {@code type}, {@code origin}, {@code to} only - never the
     * text, the contact, the response or the reason (BR4.3).
     */
    public static final String DATA_REQUEST_CREATED = "DATA_REQUEST_CREATED";

    /**
     * u4-data-requests (BR4.6): a request changed state by the administrator or by the system (verification expired);
     * details {@code requestId}, {@code type}, {@code origin}, {@code from}, {@code to} only.
     */
    public static final String DATA_REQUEST_TRANSITIONED = "DATA_REQUEST_TRANSITIONED";

    /**
     * u4-data-requests (BR4.11): the administrator started the signature verification of an EMAIL request (RECEIVED to
     * AWAITING_VERIFICATION); never the message.
     */
    public static final String DATA_REQUEST_VERIFICATION_STARTED = "DATA_REQUEST_VERIFICATION_STARTED";

    /**
     * u4-data-requests (BR4.12): a valid signature confirmed the identity (AWAITING_VERIFICATION to IN_PROGRESS);
     * never the signature.
     */
    public static final String DATA_REQUEST_VERIFIED = "DATA_REQUEST_VERIFIED";

    /** u4-data-requests (BR4.14): an open request passed its due date; published once per request, by the system. */
    public static final String DATA_REQUEST_OVERDUE = "DATA_REQUEST_OVERDUE";

    /**
     * u4-data-requests (BR4.15, NFR7.1): one run of the daily purge of the requests closed 12 months ago; actor
     * {@code system}, no tenant, details with the counts only ({@code deleted}, {@code verificationsDeleted},
     * {@code batches}, {@code result}).
     */
    public static final String DATA_REQUESTS_PURGED = "DATA_REQUESTS_PURGED";

    /**
     * u5-anonymization (BR5.2, NFR8.2, J6): the account of a DELETION request was anonymized by the administrator. Actor
     * the administrator, target the internal identifier of the account ({@code user:<id>}), details ONLY the counts
     * {@code botsStopped}, {@code sessionsRevoked} and {@code feedbackDeleted}: the validator refuses any other key.
     * Never published for a repetition (BR5.5).
     */
    public static final String ACCOUNT_ANONYMIZED = "ACCOUNT_ANONYMIZED";

    /** u5-anonymization (NFR8.2): the only keys of {@code details} of {@link #ACCOUNT_ANONYMIZED}. */
    public static final java.util.Set<String> ACCOUNT_ANONYMIZED_DETAILS =
            java.util.Set.of("botsStopped", "sessionsRevoked", "feedbackDeleted");

    /**
     * 261201-bot-delete-discovery U5 (BR3.1, NFR3.7; observability-design.md OB-3): an administrator created a version
     * of the default filter of the discovery. Published by {@code discovery.infra} in the transaction of the INSERT (a
     * failed publication rolls the version back). Actor the administrator, no tenant, target
     * {@code default-filter-version:<n>}; details: the previous version and its five values, the new version and its
     * five values, the risk weight version, {@code loosened} and, when it loosened, {@code confirmedPaper} and
     * {@code confirmedReal}.
     */
    public static final String DEFAULT_FILTER_VERSION_CREATED = "DEFAULT_FILTER_VERSION_CREATED";

    /**
     * 261201-bot-delete-discovery U5 (BR3.2, NFR3.8; security-design.md SD-4): a new version of the default filter was
     * refused (FILTER_INVALID, FILTER_BELOW_MINIMUM, FILTER_UNCHANGED, FILTER_VERSION_CONFLICT or AFFECTED_COUNT_CHANGED).
     * Written by {@code administration.infra.FilterRefusalAudit} in its own transaction after the rollback. Actor the
     * administrator, no tenant, target {@code default-filter}; details {@code code}, {@code baseVersion} and
     * {@code currentVersion} only, never the body.
     */
    public static final String DEFAULT_FILTER_VERSION_REFUSED = "DEFAULT_FILTER_VERSION_REFUSED";

    /**
     * 261221-site-comercial U3 (FR4.8, BR4.5): a request for an invite became an invitation and left the list, besides
     * the {@link #INVITE_ISSUED} of the same transaction. Actor the administrator, no tenant, target
     * {@code waitlist-request:<id>}, details {@code inviteId} only, never the e-mail. Never published for a repetition.
     */
    public static final String WAITLIST_REQUEST_INVITED = "WAITLIST_REQUEST_INVITED";

    /**
     * 261221-site-comercial U3 (FR4.8, BR4.5): the administrator deleted a request for an invite by hand. Actor the
     * administrator, no tenant, target {@code waitlist-request:<id>}, no details, never the e-mail. Never published for
     * a repetition.
     */
    public static final String WAITLIST_REQUEST_DELETED = "WAITLIST_REQUEST_DELETED";

    /**
     * 261229-cadastro-usuario U1 (BR6.1): the registration of a person was written together with the account. Actor the
     * person, target {@code user:<id>}, no details: never the name, e-mail, country, birth date or CPF.
     */
    public static final String REGISTRATION_COMPLETED = "REGISTRATION_COMPLETED";

    /**
     * 261229-cadastro-usuario U4 (BR2.5): the registration of a person who already had an account was refused. Actor the
     * person, target {@code user:<id>}, details {@code reason} only, {@code UNDERAGE} or {@code CPF_IN_USE}: never the
     * birth date, the CPF or any other value.
     */
    public static final String REGISTRATION_REFUSED = "REGISTRATION_REFUSED";

    /**
     * 261229-cadastro-usuario U6 (BR1.6, BR2.3): a person changed the own registration. Actor the person, target
     * {@code user:<id>}, details {@code fields} only: the names, from the closed list {@code fullName}, {@code email},
     * {@code country}, {@code birthDate} and {@code cpf}, of what really changed. Never a value.
     */
    public static final String REGISTRATION_CHANGED = "REGISTRATION_CHANGED";

    /**
     * 261229-cadastro-usuario U6 (BR1.5): the change of a person was refused. Actor the person, target
     * {@code user:<id>}, details {@code reason} only, always {@code CPF_IN_USE}. The registration of before stays.
     */
    public static final String REGISTRATION_CHANGE_REFUSED = "REGISTRATION_CHANGE_REFUSED";

    /**
     * 261229-cadastro-usuario U6 (BR3.5): an administrator corrected the registration of a person. Actor the
     * administrator, target {@code user:<id>}, details {@code fields} only. The written reason is never here.
     */
    public static final String REGISTRATION_CORRECTED = "REGISTRATION_CORRECTED";

    /**
     * 261229-cadastro-usuario U6 (BR3.2, BR3.4): a correction was refused. Actor the administrator, target
     * {@code user:<id>}, details {@code reason} only, {@code UNDERAGE} or {@code CPF_IN_USE}.
     */
    public static final String REGISTRATION_CORRECTION_REFUSED = "REGISTRATION_CORRECTION_REFUSED";

    /**
     * 261229-cadastro-usuario U7 (BR1.5, NFR10.1): an administrator blocked an account. Actor the administrator, target
     * {@code user:<id>}, no details: the written reason is never here. Never published when the account was already
     * blocked nor for a repetition.
     */
    public static final String ACCOUNT_BLOCKED = "ACCOUNT_BLOCKED";

    /** 261229-cadastro-usuario U7 (BR2.2): the block was taken away; same rules as {@link #ACCOUNT_BLOCKED}. */
    public static final String ACCOUNT_UNBLOCKED = "ACCOUNT_UNBLOCKED";

    private AuditActions() {}
}
