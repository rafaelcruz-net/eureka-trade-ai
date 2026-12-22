package com.memetrade.waitlist.api;

import java.time.LocalDate;

/** The new requests of one UTC day. */
public record DailyCount(LocalDate day, int count) {}
