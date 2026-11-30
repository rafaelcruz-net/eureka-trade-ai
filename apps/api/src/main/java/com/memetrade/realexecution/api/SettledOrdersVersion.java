package com.memetrade.realexecution.api;

import java.time.Instant;
import java.util.Optional;

/**
 * 261121-paper-real-unico U2, loop-back 2 (decision F8): the version of the settled orders of a person, with exactly the
 * filter of {@link RealExecutionPort#streamSettledOrders}: their number (an order settled or purged changes it) and the
 * newest {@code updated_at} (every change of an order writes it). Two equal versions read the same orders.
 *
 * @param count the settled orders of the person
 * @param lastUpdatedAt the newest {@code updated_at} among them; empty without one
 */
public record SettledOrdersVersion(long count, Optional<Instant> lastUpdatedAt) {}
