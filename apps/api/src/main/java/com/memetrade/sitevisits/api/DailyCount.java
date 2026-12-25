package com.memetrade.sitevisits.api;

import java.time.LocalDate;

/** The visits of one UTC day. */
public record DailyCount(LocalDate day, long count) {}
