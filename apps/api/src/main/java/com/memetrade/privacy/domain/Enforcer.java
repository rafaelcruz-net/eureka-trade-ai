package com.memetrade.privacy.domain;

import com.memetrade.shared.retention.RetentionAnchor;
import com.memetrade.shared.retention.RetentionTerm;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Who applies the period of a row (entities.md Enforcer): a purge of the code (PURGE, by its id), the account itself
 * (GUARD, only for "while the account exists") or a Unit still to come (PLANNED, only through the pending list).
 *
 * <p>261211-canvas-charts U1 (BR4.3, ADR-004): a GUARD row may also declare purges of part of its data with a period
 * shorter than the account ({@link #guardedPurges()}), for example the hourly snapshots of the P&L PAPER, deleted after
 * 31 days inside the row PAPER_HISTORY. The conformance holds each of them against the declaration (J7) of its purge,
 * like a PURGE row; the text of the policy does not change.
 */
public record Enforcer(
        Kind kind, Optional<String> purgeId, Optional<String> plannedUnit, List<GuardedPurge> guardedPurges) {

    public enum Kind {
        PURGE,
        GUARD,
        PLANNED
    }

    /** A purge with a fixed period of part of the data of a GUARD row. */
    public record GuardedPurge(String purgeId, RetentionTerm term, RetentionAnchor anchor) {
        public GuardedPurge {
            Objects.requireNonNull(term, "term");
            Objects.requireNonNull(anchor, "anchor");
            if (purgeId == null || purgeId.isBlank()) {
                throw new IllegalArgumentException("A guarded purge needs the id of its purge");
            }
        }

        /** {@code 31 days from CREATED (pnlSnapshotPurge)}: the form of the conformance messages. */
        public String describe() {
            return term + " from " + anchor + " (" + purgeId + ")";
        }
    }

    public Enforcer {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(purgeId, "purgeId");
        Objects.requireNonNull(plannedUnit, "plannedUnit");
        guardedPurges = List.copyOf(guardedPurges);
        if ((kind == Kind.PURGE) != purgeId.isPresent() || (kind == Kind.PLANNED) != plannedUnit.isPresent()) {
            throw new IllegalArgumentException("PURGE names its purge, PLANNED its Unit, GUARD neither");
        }
        if (kind != Kind.GUARD && !guardedPurges.isEmpty()) {
            throw new IllegalArgumentException("Only a GUARD row declares purges of part of its data");
        }
    }

    public Enforcer(Kind kind, Optional<String> purgeId, Optional<String> plannedUnit) {
        this(kind, purgeId, plannedUnit, List.of());
    }

    public static Enforcer purge(String purgeId) {
        return new Enforcer(Kind.PURGE, Optional.of(purgeId), Optional.empty());
    }

    public static Enforcer guard(GuardedPurge... guardedPurges) {
        return new Enforcer(Kind.GUARD, Optional.empty(), Optional.empty(), List.of(guardedPurges));
    }

    public static Enforcer planned(String unit) {
        return new Enforcer(Kind.PLANNED, Optional.empty(), Optional.of(unit));
    }
}
