package com.memetrade.ledger.api;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * 261216-web-canvas-fidelity U2 (C1; BR2.1, BR2.2; performance-design.md "Última ordem na lista de bots"): the result
 * of the batch read of the last PAPER execution of the bots of a page. Never a technical exception for the caller: a
 * failure or the statement timeout of the read becomes {@link Unavailable} with its code, and the caller shows the
 * bots of that mode as unknown.
 */
public sealed interface LastOrderRead {

    /** The instant of the last execution of each bot that has one; a bot that never executed is absent. */
    record Available(Map<UUID, Instant> lastAt) implements LastOrderRead {

        public Available {
            lastAt = Map.copyOf(Objects.requireNonNull(lastAt));
        }
    }

    /**
     * The read failed: {@code code} is {@code TIMEOUT} for the statement timeout (57014), otherwise the simple name of
     * the exception; never SQL, a value nor an address.
     */
    record Unavailable(String code) implements LastOrderRead {

        public Unavailable {
            Objects.requireNonNull(code);
        }
    }
}
