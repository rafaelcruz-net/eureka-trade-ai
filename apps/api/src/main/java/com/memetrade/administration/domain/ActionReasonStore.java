package com.memetrade.administration.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Keeps the reasons of the administrators, outside the audit trail (261229-cadastro-usuario U6, BR3.5, C12). */
public interface ActionReasonStore {

    /** What was done; the names are the ones of the database. */
    enum Action {
        REGISTRATION_CORRECTED,
        /** U7: the reason of a block is not here, because it leaves with the block. */
        ACCOUNT_UNBLOCKED
    }

    /** One reason of one action over one account. */
    record ActionReason(
            UUID tenantId, UUID accountId, Action action, ActionReasonText reason, UUID adminId, Instant recordedAt) {

        public ActionReason {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(accountId, "accountId");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(adminId, "adminId");
            Objects.requireNonNull(recordedAt, "recordedAt");
        }
    }

    /** Writes the reason in the transaction of the action, which is mandatory. */
    void record(ActionReason reason);
}
