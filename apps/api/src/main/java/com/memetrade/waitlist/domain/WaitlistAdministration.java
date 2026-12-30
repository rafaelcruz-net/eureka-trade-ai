package com.memetrade.waitlist.domain;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.IdentityAdministration;
import com.memetrade.identity.api.InviteView;
import com.memetrade.identity.api.IssuedInvite;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.waitlist.api.WaitlistRequestView;
import com.memetrade.waitlist.api.WaitlistRequests;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * What the administrator does with a request for an invite (261221-site-comercial U3; F3, F4): it becomes an invitation
 * or it is deleted by hand. Each operation is ONE transaction with the common idempotency mechanism, so a failure of any
 * step, the audit included, leaves the request in the list with its date and no invitation (BR2.1, BR3.2).
 *
 * <p>The deletion comes before the issuance: two actions on the same request queue on its row, and the one that finds it
 * already deleted issues nothing (BR2.2). The caller has checked the ADMIN role. The e-mail of the request goes to the
 * invitation and nowhere else (261229-cadastro-usuario U2 BR2.1): no audit record, stored answer or message of here
 * carries it (BR4.5, BR4.6). Whether the invitation keeps it is a rule of the Identity.
 */
public class WaitlistAdministration {

    private static final int CREATED = 201;
    private static final int NO_CONTENT = 204;

    private final WaitlistRequests requests;
    private final IdentityAdministration identity;
    private final IdempotencyGuard idempotency;
    private final AuditEventPublisher audit;
    private final TransactionTemplate transactions;
    private final ObjectMapper json;
    private final Clock clock;
    private final Supplier<String> correlationId;

    public WaitlistAdministration(
            WaitlistRequests requests,
            IdentityAdministration identity,
            IdempotencyGuard idempotency,
            AuditEventPublisher audit,
            TransactionTemplate transactions,
            ObjectMapper json,
            Clock clock,
            Supplier<String> correlationId) {
        this.requests = Objects.requireNonNull(requests, "requests");
        this.identity = Objects.requireNonNull(identity, "identity");
        this.idempotency = Objects.requireNonNull(idempotency, "idempotency");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.json = Objects.requireNonNull(json, "json");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.correlationId = Objects.requireNonNull(correlationId, "correlationId");
    }

    /**
     * Turns the request into an invitation (BR2.1 to BR2.5). The same key and content give the same invitation as it is
     * now, without the code; a refusal is not kept, so the same key may try again.
     *
     * @throws ApiException {@code 404 WAITLIST_REQUEST_NOT_FOUND} when the request left the list or completed its term,
     *     checked before the tenant and the validity; {@code 422} on {@code tenantId} or {@code expiresAt}; {@code 409
     *     IDEMPOTENCY_CONFLICT}
     */
    public Invitation invite(UUID requestId, UUID tenantId, Instant expiresAt, Principal admin, IdempotencyKey key) {
        IdempotencyRequest call = idempotent(
                IdempotentOperation.ADMIN_WAITLIST_INVITE, admin, key, requestId + "\n" + tenantId + "\n" + expiresAt);
        AtomicReference<IssuedInvite> fresh = new AtomicReference<>();
        IdempotentResponse stored = transactions.execute(status -> idempotency.execute(call, () -> {
            // find hides a request past its term; delete does not, and answers false to whoever lost the row. The
            // e-mail is read before the deletion, because it only exists in the row that goes.
            WaitlistRequestView request = requests.find(requestId).orElseThrow(WaitlistAdministration::notFound);
            if (!requests.delete(requestId)) {
                throw notFound();
            }
            IssuedInvite issued = identity.issue(tenantId, expiresAt, EmailAddress.parse(request.email()), admin);
            record(
                    AuditActions.WAITLIST_REQUEST_INVITED,
                    requestId,
                    admin,
                    Map.of("inviteId", issued.invite().inviteId().toString()));
            fresh.set(issued);
            return IdempotentOutcome.of(IdempotentResponse.fresh(CREATED, write(issued.invite())));
        }));
        if (stored.replayed()) {
            // The stored answer has no e-mail and may be old: the Identity tells the present state (BR4.1).
            return new Invitation(identity.current(read(stored.body()).inviteId(), admin), Optional.empty());
        }
        IssuedInvite issued = fresh.get();
        return new Invitation(issued.invite(), Optional.of(issued.code()));
    }

    /**
     * Deletes the request by hand (BR3.2), also one that completed its term and was not purged yet.
     *
     * @return true when the answer repeats a previous one of the same key
     * @throws ApiException {@code 404 WAITLIST_REQUEST_NOT_FOUND} or {@code 409 IDEMPOTENCY_CONFLICT}
     */
    public boolean delete(UUID requestId, Principal admin, IdempotencyKey key) {
        IdempotencyRequest call =
                idempotent(IdempotentOperation.ADMIN_WAITLIST_DELETE, admin, key, requestId.toString());
        return transactions
                .execute(status -> idempotency.execute(call, () -> {
                    if (!requests.delete(requestId)) {
                        throw notFound();
                    }
                    record(AuditActions.WAITLIST_REQUEST_DELETED, requestId, admin, Map.of());
                    return IdempotentOutcome.of(IdempotentResponse.fresh(NO_CONTENT, null));
                }))
                .replayed();
    }

    /**
     * An invitation issued from a request.
     *
     * @param code only in the first answer, after the commit; empty in a repetition
     */
    public record Invitation(InviteView invite, Optional<String> code) {

        @Override
        public String toString() {
            // The code never reaches a log.
            return "Invitation[inviteId=" + invite.inviteId() + ", replayed=" + code.isEmpty() + "]";
        }
    }

    private void record(String action, UUID requestId, Principal admin, Map<String, String> details) {
        audit.publish(AuditEventCommand.admin(
                admin.userId(),
                action,
                "waitlist-request:" + requestId,
                correlationId.get(),
                clock.instant(),
                details));
    }

    private static ApiException notFound() {
        return new ApiException(ErrorCode.WAITLIST_REQUEST_NOT_FOUND, "The request is no longer in the waitlist.");
    }

    private static IdempotencyRequest idempotent(
            IdempotentOperation operation, Principal admin, IdempotencyKey key, String content) {
        return new IdempotencyRequest(
                operation, IdempotencyScope.authenticated(admin, operation), key, digest(content));
    }

    /** The invitation as every other route shows it: the view has no code and no e-mail. */
    private String write(InviteView invite) {
        try {
            return json.writeValueAsString(invite);
        } catch (JsonProcessingException impossible) {
            throw new IllegalStateException("The invitation could not be serialised", impossible);
        }
    }

    private InviteView read(String body) {
        try {
            return json.readValue(body, InviteView.class);
        } catch (JsonProcessingException corrupted) {
            throw new IllegalStateException("The stored invitation could not be read", corrupted);
        }
    }

    private static String digest(String content) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is part of every Java runtime", impossible);
        }
    }
}
