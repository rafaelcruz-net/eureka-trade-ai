package com.memetrade.bots.application;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;

/**
 * 261201-bot-delete-discovery U2, contract C2 {@code DeletionResult} (entities.md): what a deletion did. The deadline of
 * the undo is the one recorded in the mark (UTC), {@code null} when the draft was really deleted.
 */
@Schema(name = "DeletionResult")
public record DeletionResultView(
        @Schema(
                requiredMode = RequiredMode.REQUIRED,
                allowableValues = {"MARKED", "HARD_DELETED"})
        String outcome,

        @Schema(
                requiredMode = RequiredMode.REQUIRED,
                types = {"string", "null"},
                format = "date-time",
                description = "Prazo do desfazer no servidor (15 s depois da exclusão); null quando HARD_DELETED")
        @JsonInclude(JsonInclude.Include.ALWAYS)
        Instant undoDeadline) {

    public static DeletionResultView marked(Instant undoDeadline) {
        return new DeletionResultView("MARKED", undoDeadline);
    }

    public static DeletionResultView hardDeleted() {
        return new DeletionResultView("HARD_DELETED", null);
    }
}
