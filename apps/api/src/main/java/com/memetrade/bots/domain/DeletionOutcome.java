package com.memetrade.bots.domain;

import com.memetrade.bots.api.BotState;
import java.time.Instant;
import java.util.Objects;

/**
 * 261201-bot-delete-discovery U2 (BR1.2 to BR1.4, BR2.1, BR2.3): what a deletion does to a bot, decided by
 * {@link BotDeletionPolicy}: a mark (new or already there), a real deletion of a draft that never operated, or a
 * refusal.
 */
public sealed interface DeletionOutcome {

    /**
     * BR2.1, BR2.3: the bot is (or already was) marked as deleted.
     *
     * @param alreadyMarked true when the mark existed before: no new effect, no audit, no metric, no new version
     */
    record Marked(Instant deletedAt, Instant undoDeadline, BotState stateBeforeDeletion, boolean alreadyMarked)
            implements DeletionOutcome {
        public Marked {
            Objects.requireNonNull(deletedAt, "deletedAt");
            Objects.requireNonNull(undoDeadline, "undoDeadline");
            Objects.requireNonNull(stateBeforeDeletion, "stateBeforeDeletion");
        }
    }

    /** BR1.3: the draft without limits and without orders is really deleted (no undo). */
    record HardDeleted() implements DeletionOutcome {}

    /** BR1.2, BR1.4: nothing changes; the refusal is audited after the rollback (BR1.6). */
    record Refused(DeletionRefusal refusal) implements DeletionOutcome {
        public Refused {
            Objects.requireNonNull(refusal, "refusal");
        }
    }
}
