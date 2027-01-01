package com.memetrade.shared.error;

import java.net.URI;

/**
 * Machine-readable error codes of the API (contract-summary.md, "Códigos de erro de domínio"). Each code has a
 * stable problem {@code type} per category and its HTTP status. Domain errors are 4xx; technical errors 5xx/503.
 */
public enum ErrorCode {
    VALIDATION_FAILED(400, "validation", "Validation failed"),
    UNAUTHENTICATED(401, "authentication", "Authentication required"),
    LOGIN_CHALLENGE_REJECTED(401, "authentication", "Login challenge rejected"),
    FORBIDDEN_ROLE(403, "authorization", "Role not allowed"),
    REAL_MODE_UNAVAILABLE(403, "authorization", "REAL mode is unavailable"),
    NOT_FOUND(404, "not-found", "Resource not found"),
    METHOD_NOT_ALLOWED(405, "validation", "Method not allowed"),
    IDEMPOTENCY_CONFLICT(409, "conflict", "Idempotency key conflict"),
    /** U4 (BR4.2): an ACTIVE or RETIRED weight version never changes; a RETIRED one is never activated again. */
    WEIGHT_SET_NOT_EDITABLE(409, "conflict", "Weight set not editable"),
    RATE_LIMITED(429, "rate-limit", "Too many requests"),
    INTERNAL_ERROR(500, "internal", "Internal error"),
    SERVICE_UNAVAILABLE(503, "unavailable", "Service unavailable"),
    /**
     * 261211-canvas-charts U3 (C4, BR4.2): no collection ever brought the token of the price series; market data, not a
     * resource of an account, so it has a stable type of its own, distinct from {@link #NOT_FOUND}.
     */
    TOKEN_NOT_FOUND(404, "token-not-found", "Token not found"),
    /** U4 (BR1.4, AC2.3.3): every market source FAILED; the problem lists the state of each source. */
    SOURCE_UNAVAILABLE(503, "unavailable", "Market sources unavailable"),
    /**
     * U3 (BR1.1): a well-formed request whose values break a business rule (the tenant or the validity of an
     * invitation) is {@code 422} with the machine code {@code VALIDATION_FAILED} and the list of fields (C8).
     */
    UNPROCESSABLE_FIELDS(422, "validation", "Validation failed", "VALIDATION_FAILED"),
    /** U3 (BR2.1, BR3.2): unknown or malformed invitation code; the same generic answer for both (NFR6.7). */
    INVITE_NOT_FOUND(404, "not-found", "Invitation not found"),
    /** U3 (BR3.2): the invitation is EXPIRED, REVOKED or USED, or its tenant is not ACTIVE; {@code reason} says which. */
    INVITE_INVALID(422, "invitation", "Invitation cannot be used"),
    /** U3 (BR3.1): the current version of the terms and risk notice was not accepted. */
    TERMS_NOT_ACCEPTED(422, "invitation", "Terms not accepted"),
    /** U3 (BR3.7): the wallet already has an account; it signs in through the normal entry. */
    WALLET_ALREADY_LINKED(409, "conflict", "Wallet already linked"),
    /** U3 (BR1.4): only a PENDING invitation can be revoked; {@code reason} is USED or EXPIRED. */
    INVITE_NOT_REVOCABLE(409, "conflict", "Invitation cannot be revoked"),
    /**
     * U5 (BR2.1, AC4.4.3): a bot transition outside the table of the annex; nothing changes. u4-data-requests (BR4.5,
     * contract-summary.md): reused by the data subject requests, so the title is generic and the {@code detail} says
     * which transition.
     */
    INVALID_TRANSITION(409, "conflict", "Invalid state transition"),
    /** U5 (BR2.2, AC4.3.2): the person already has 3 active bots. */
    ACTIVE_BOT_LIMIT(409, "conflict", "Active bot limit reached"),
    /** U5 (BR2.4, AC7.2.3): the kill switch is on; start and resume are refused. */
    PAUSED_BY_SYSTEM(409, "conflict", "Paused by the system"),
    /** U5 (BR2.4, AC4.7.5): resume after the daily loss with a limit not above the loss of the UTC day. */
    DAILY_LOSS_LIMIT_REACHED(409, "conflict", "Daily loss limit reached"),
    /** U5 (BR1.5, AC4.2.3): incoherent limits (order above token exposure or token exposure above total). */
    LIMIT_INCOHERENT(422, "validation", "Incoherent limits"),
    /** U5 (BR1.4, AC4.2.4): virtual balance above the cap of the platform. */
    VIRTUAL_BALANCE_ABOVE_CAP(422, "validation", "Virtual balance above the cap"),
    /** U5 (BR1.1 to BR1.7): a well-formed draft or limits body whose values break a rule; the fields say which. */
    BOT_VALIDATION_FAILED(422, "validation", "Validation failed", "VALIDATION_FAILED"),
    /**
     * 261201-bot-delete-discovery U1 (BR1.2, BR1.3, BR4.1): a malformed token selection (DISCOVERY with tokens or rules,
     * more than 5 rules, a repeated field, a negative value) or a REAL bot in discovery before the U3.
     */
    BOT_SELECTION_INVALID(422, "validation", "Invalid token selection"),
    /** 261201-bot-delete-discovery U1 (BR4.3): the selection of an ACTIVE or CLOSING_PENDING bot is not edited. */
    BOT_STATE_FORBIDS_EDIT(409, "conflict", "Bot state forbids the edit"),
    /** 261201-bot-delete-discovery U1 (BR4.3, NFR5.10): the version of the bot changed during the write. */
    BOT_CONFLICT(409, "conflict", "Bot changed concurrently"),
    /**
     * 261201-bot-delete-discovery U2 (BR1.2): the bot is ACTIVE, PAUSED or CLOSING_PENDING, or has an open PAPER
     * position; {@code reason}, {@code state} and {@code openPositions} say which.
     */
    BOT_DELETE_NOT_ALLOWED(409, "conflict", "Bot cannot be deleted now"),
    /** 261201-bot-delete-discovery U2 (BR1.4): the deletion of a REAL bot is not available before the U4. */
    REAL_DELETE_NOT_AVAILABLE(409, "conflict", "REAL bot deletion not available"),
    /** 261201-bot-delete-discovery U2 (BR3.1): the undo arrived after the deadline of the mark; the bot stays deleted. */
    UNDO_WINDOW_EXPIRED(409, "conflict", "Undo window expired"),
    /** 261201-bot-delete-discovery U4 (BR1.1): a close request of a PAPER bot, or of a REAL bot that is not STOPPED. */
    BOT_STATE_FORBIDS_CLOSE(409, "conflict", "Bot state forbids closing the positions"),
    /**
     * 261201-bot-delete-discovery U4 (BR1.2, C4): a close request with the REAL or the close requests switched off; the
     * way out is the withdrawal. The machine code is {@code REAL_DISABLED} (the 403 of the routes of the REAL keeps its
     * own constant).
     */
    CLOSE_REAL_DISABLED(409, "conflict", "REAL is disabled; use the withdrawal", "REAL_DISABLED"),
    /** 261201-bot-delete-discovery U4 (BR1.3): the bot already has an open close request. */
    CLOSE_REQUEST_ALREADY_OPEN(409, "conflict", "A close request is already open"),
    /** 261201-bot-delete-discovery U4 (BR1.5): the bot has no open REAL position (ORDER_IN_PROGRESS is reused). */
    NO_OPEN_POSITIONS(409, "conflict", "The bot has no open position"),
    /** 261201-bot-delete-discovery U4 (BR2.1, NFR4.3): the REAL positions of the bot could not be read; nothing changed. */
    POSITIONS_UNAVAILABLE(503, "unavailable", "Positions unavailable"),
    /**
     * 261201-bot-delete-discovery U3 (BR1.1, BR1.2, BR1.9): a REAL bot in discovery is validated, edited to the
     * discovery or activated only with the acceptance that it chooses alone the tokens it buys; nothing was written.
     */
    REAL_DISCOVERY_ACCEPTANCE_REQUIRED(422, "validation", "Real discovery acceptance required"),
    /**
     * 261201-bot-delete-discovery U5 (BR1.2): a new version of the default filter without exactly the five fields,
     * with a swapped operator, a value that is not an exact decimal or decimals where none is allowed.
     */
    FILTER_INVALID(422, "validation", "Invalid default filter"),
    /** 261201-bot-delete-discovery U5 (BR1.3): a field below its fixed minimum, or a risk above the MEDIUM bound. */
    FILTER_BELOW_MINIMUM(422, "validation", "Default filter below the minimum"),
    /** 261201-bot-delete-discovery U5 (BR1.6): the five values equal the version in force; nothing was created. */
    FILTER_UNCHANGED(422, "validation", "Default filter unchanged"),
    /** 261201-bot-delete-discovery U5 (BR1.5, SC-3): the base version is not the version in force any more. */
    FILTER_VERSION_CONFLICT(409, "conflict", "Default filter version conflict"),
    /** 261201-bot-delete-discovery U5 (BR2.3): the count of the affected bots changed or was not confirmed. */
    AFFECTED_COUNT_CHANGED(409, "conflict", "Affected bot count changed"),
    /** 261201-bot-delete-discovery U5 (BR1.4, NFR10.2): the ACTIVE risk weights could not be read; nothing created. */
    RISK_WEIGHTS_UNAVAILABLE(503, "unavailable", "Risk weights unavailable"),
    /** 261201-bot-delete-discovery U5 (BR2.2, NFR10.2): the affected bots could not be counted; nothing created. */
    AFFECTED_COUNT_UNAVAILABLE(503, "unavailable", "Affected bot count unavailable"),
    /** 261201-bot-delete-discovery U1 (SD-3, NFR3.6): the body of a selection or draft is above the limit. */
    PAYLOAD_TOO_LARGE(413, "validation", "Payload too large"),
    /**
     * u3-reacceptance (BR3.1, L3): a guest without an acceptance of the effective current version of the terms; every
     * guest route outside the allowed prefixes answers this, with {@code currentVersion} in the problem.
     */
    TERMS_REACCEPTANCE_REQUIRED(403, "terms", "Terms reacceptance required"),
    /** u3-reacceptance (BR3.6, L2): the accepted version is not the effective current one; nothing is recorded. */
    TERMS_VERSION_OUTDATED(409, "terms", "Terms version outdated"),
    /**
     * u4-data-requests (BR4.2, P1, P2): the person already has an open request (RECEIVED, AWAITING_VERIFICATION or
     * IN_PROGRESS) of the same type, from any origin.
     */
    DATA_REQUEST_ALREADY_OPEN(409, "data-request", "Data request already open"),
    /** u4-data-requests (BR4.5, BR4.12, P2): the request is DONE or REFUSED; nothing changes. */
    DATA_REQUEST_CLOSED(409, "data-request", "Data request closed"),
    /** u4-data-requests (BR4.9, P2): an EMAIL request needs a confirmed identity before the summary is released. */
    IDENTITY_NOT_VERIFIED(409, "data-request", "Identity not verified"),
    /** u4-data-requests (BR4.12, P2): the verification message is past its 24 hours. */
    VERIFICATION_EXPIRED(409, "data-request", "Verification expired"),
    /** u4-data-requests (BR4.12, P2): the verification was already confirmed; it is single-use. */
    VERIFICATION_ALREADY_USED(409, "data-request", "Verification already used"),
    /**
     * u4-data-requests (BR4.12, P2): the signature is not the signature of the wallet of the account over the message;
     * the request keeps waiting.
     */
    VERIFICATION_INVALID(422, "data-request", "Verification invalid"),
    /** u5-anonymization (BR5.1, P2): the body does not carry the exact confirmation {@code ANONIMIZAR}. */
    CONFIRMATION_REQUIRED(422, "data-request", "Confirmation required"),
    /** u5-anonymization (BR5.1, P2): only a DELETION request IN_PROGRESS is anonymized; nothing changes. */
    REQUEST_NOT_ELIGIBLE(409, "data-request", "Request not eligible"),
    /** u5-anonymization (BR5.1, P2): the request is not linked to an account; nothing changes. */
    NO_LINKED_ACCOUNT(409, "data-request", "No linked account"),
    /** u5-anonymization (BR5.1, NFR2.1): the linked account is an ADMIN account, never anonymized. */
    ADMIN_ACCOUNT_NOT_ANONYMIZABLE(409, "data-request", "Administrator account not anonymizable"),
    /**
     * u5-anonymization (NFR5.4): a row lock was not obtained within {@code lock_timeout}; nothing changed and the same
     * Idempotency-Key may be repeated ({@code Retry-After}).
     */
    LOCK_TIMEOUT(503, "unavailable", "Lock not obtained in time"),
    /** 261113-trading-real-bot (contract-summary.md "Códigos de erro novos"), U1 of the bot wallet. */
    REAL_DISABLED(403, "real", "REAL is disabled in this environment"),
    REAL_NOT_RELEASED(403, "real", "REAL is not released for this account"),
    /**
     * 261121-paper-real-unico U1 (BR2.4, BR3.3, C1, C3): the person cannot create a REAL bot now (or has no limits to
     * show); {@code reason} carries the strongest reason: KILL_SWITCH, REAL_DISABLED, WALLET_INACTIVE, NOT_RELEASED or
     * QUARANTINE.
     */
    REAL_NOT_ELIGIBLE(409, "real", "REAL not eligible"),
    BOT_WALLET_ALREADY_ACTIVE(409, "conflict", "Bot wallet already active"),
    BOT_WALLET_NOT_ACTIVE(409, "conflict", "Bot wallet not active"),
    REAL_PAUSED(409, "conflict", "REAL paused"),
    REAL_NOT_PAUSED(409, "conflict", "REAL not paused by the person"),
    ORDER_AMBIGUOUS(409, "conflict", "An ambiguous order or withdrawal is still open"),
    CONSENT_INVALID(422, "consent", "Consent invalid"),
    CONSENT_EXPIRED(422, "consent", "Consent expired"),
    CAP_ABOVE_MAXIMUM(422, "validation", "Cap above the maximum"),
    INSUFFICIENT_FREE_BALANCE(422, "balance", "Insufficient free balance"),
    WITHDRAWAL_DESTINATION_INVALID(422, "withdrawal", "Withdrawal destination invalid"),
    SIGNING_POLICY_REFUSED(422, "signing", "Signing policy refused"),
    // 261113-trading-real-bot U4 (contract-summary.md "Códigos de erro novos", R3).
    SIGNING_DEADLINE_EXPIRED(409, "signing", "Signing deadline expired"),
    SIGNED_MESSAGE_MISMATCH(422, "signing", "Signed message mismatch"),
    ORDER_ALREADY_IN_PROGRESS(409, "conflict", "A liquidation is already in progress"),
    // 261113-trading-real-bot U5 (R4, contract addendum of the U5): the operations of the REAL.
    /** BR1.2: the person already has a release not revoked on the network. */
    RELEASE_EXISTS(409, "real", "Release already exists"),
    /** BR1.3: on the MAINNET a guest needs the founder released first. */
    FOUNDER_FIRST(409, "real", "The founder is released first"),
    /** BR1.3: the MAINNET already has 20 guests released. */
    PILOT_FULL(409, "real", "The pilot is full"),
    /** BR1.2: the person has no ACTIVE bot wallet. */
    NO_BOT_WALLET(422, "real", "No active bot wallet"),
    /** BR1.2: the person did not accept the REAL terms (v3). */
    TERMS_V3_MISSING(422, "real", "REAL terms not accepted"),
    /** BR4.1: the administrator only lowers the cap. */
    CAP_ONLY_LOWERED(422, "real", "The cap is only lowered"),
    /** BR2.3: the divergence is not OPEN (COMPENSATED or RESOLVED). */
    DIVERGENCE_NOT_OPEN(409, "conflict", "Divergence not open"),
    /** BR2.3: an item of the compensation is not the difference measured by the last reconciliation. */
    COMPENSATION_MISMATCH(422, "real", "Compensation does not match the measure"),
    /** BR2.4: above the smaller balance while a divergence or the restore is open; the rest can be withdrawn. */
    WITHDRAWAL_LIMITED_BY_DIVERGENCE(422, "withdrawal", "Withdrawal limited by a divergence"),
    /** BR6.1: the bot wallet still holds a balance; withdraw it first. */
    BALANCE(409, "real", "The bot wallet still holds a balance"),
    /** BR6.1: the bot wallet still holds a position; sell it and withdraw first. */
    POSITION(409, "real", "The bot wallet still holds a position"),
    /** BR6.1: an order or a withdrawal of the bot wallet is in progress. */
    ORDER_IN_PROGRESS(409, "real", "An order or a withdrawal is in progress"),
    /** BR2.5: the restore is confirmed only when every wallet reconciled CLEAN after it. */
    RESTORE_NOT_CLEAN(409, "real", "The restore is not clean yet"),
    // 261113-trading-real-bot U7 (contract addendum of the U7, R5): the conditional exits and the fiscal export.
    /** BR9.3, BR8.1: the conditional exits are switched off in this environment (creation and the AUTO_EXITS mode). */
    EXITS_DISABLED(403, "real", "Conditional exits are disabled"),
    /** BR4.1: a conditional is created only in the mode "Automática nas saídas" (AUTO_EXITS). */
    EXITS_MODE_REQUIRED(403, "real", "The AUTO_EXITS mode is required"),
    /** BR3.1: the position already has a conditional that is not final. */
    CONDITIONAL_ALREADY_OPEN(409, "conflict", "A conditional is already open on the position"),
    /** BR3.3: the position has no current price in USD (unknown in the U2). */
    PRICE_UNKNOWN(422, "real", "The current price is unknown"),
    /** BR3.4: in an OCO the take-profit must be above the stop. */
    TP_NOT_ABOVE_SL(422, "real", "The take-profit is not above the stop"),
    /** BR3.4: the stop must be below the current price and the take-profit above it. */
    TRIGGER_ON_WRONG_SIDE(422, "real", "A trigger price is on the wrong side of the current price"),
    /** BR2.6: a stop below 50% of the current price or a take-profit above 10 times it. */
    TRIGGER_OUT_OF_BOUNDS(422, "real", "A trigger price is out of bounds"),
    /** BR3.5: the Jupiter refused the conditional (its own minimum distance, for example). */
    TRIGGER_REJECTED(422, "real", "The conditional was refused by the provider"),
    /** BR4.1: the token is on the block list of the REAL. */
    TOKEN_BLOCKED(422, "real", "The token is blocked"),
    /** BR4.3: the position is already zero (the conditional filled); nothing is sent. */
    NOTHING_TO_SELL(409, "conflict", "Nothing to sell"),
    /** logical-components.md: the automatic exit of the position is being cancelled; try again in a moment. */
    EXIT_CANCELLING(409, "conflict", "The automatic exit is being cancelled"),
    /** BR6.9: the anonymization is refused while a conditional is not final. */
    OPEN_CONDITIONALS(409, "real", "Conditional exits are still open"),
    /**
     * 261221-site-comercial U3 (C3, BR2.3, BR3.2): the request for an invite is no longer in the list (invited, deleted
     * or, for an invitation, past its term); nothing was issued or deleted.
     */
    WAITLIST_REQUEST_NOT_FOUND(404, "not-found", "Waitlist request not found"),
    /** 261229-cadastro-usuario U1 (BR2.1, C1): the person is not 18 yet; nothing was written. */
    UNDERAGE(422, "registration", "Minimum age not reached"),
    /** 261229-cadastro-usuario U1 (BR2.2, C1): not the e-mail of the invitation; the answer never says which it is. */
    INVITE_EMAIL_MISMATCH(422, "registration", "E-mail does not match the invitation"),
    /**
     * 261229-cadastro-usuario U1 (BR2.5, C1): the registration was not accepted; the answer has one fixed text and no
     * reason, because it must not say that a CPF has an account.
     */
    REGISTRATION_NOT_ACCEPTED(409, "registration", "Registration not accepted"),
    /** 261229-cadastro-usuario U4 (BR1.1, C2): the account already has its registration; nothing was written. */
    REGISTRATION_ALREADY_COMPLETE(409, "registration", "Registration already complete"),
    /** 261229-cadastro-usuario U6 (BR1.3, C3, C6): the data changed after they were read; nothing was written. */
    REGISTRATION_CHANGED(409, "registration", "Registration changed"),
    /**
     * 261229-cadastro-usuario U6 (BR3.4, C6): only for the administrator, who may know that the CPF has an account; a
     * person gets {@link #REGISTRATION_NOT_ACCEPTED}. Nothing was written.
     */
    CPF_ALREADY_REGISTERED(409, "registration", "CPF already registered"),
    /** 261229-cadastro-usuario U4 (BR4.3, C2): a route that is closed while the registration is missing. */
    REGISTRATION_REQUIRED(403, "registration", "Registration required"),
    /** 261229-cadastro-usuario U4 (BR4.3, C2): a route that is closed after a refusal; the answer never says why. */
    REGISTRATION_REFUSED(403, "registration", "Registration refused"),
    /**
     * 261229-cadastro-usuario U7 (BR4.1): a route that is closed for an account blocked by an administrator; the answer
     * never says why. The way out, with the withdrawal, stays open.
     */
    ACCOUNT_BLOCKED(403, "account", "Account blocked"),
    /** 261229-cadastro-usuario U7 (BR1.2, C6): the block of an administrator, also of the one who asks. */
    ADMIN_ACCOUNT_NOT_BLOCKABLE(409, "account", "Administrator account cannot be blocked"),
    UPSTREAM_UNAVAILABLE(503, "unavailable", "Upstream unavailable");

    private static final String TYPE_BASE = "https://memetrade.app/problems/";

    private final int status;
    private final String category;
    private final String title;
    private final String code;

    ErrorCode(int status, String category, String title) {
        this(status, category, title, null);
    }

    ErrorCode(int status, String category, String title, String code) {
        this.status = status;
        this.category = category;
        this.title = title;
        this.code = code;
    }

    public int status() {
        return status;
    }

    /** The machine-readable {@code code} of the problem: the constant name unless the constant names another one. */
    public String code() {
        return code == null ? name() : code;
    }

    public String title() {
        return title;
    }

    public URI type() {
        return URI.create(TYPE_BASE + category);
    }
}
