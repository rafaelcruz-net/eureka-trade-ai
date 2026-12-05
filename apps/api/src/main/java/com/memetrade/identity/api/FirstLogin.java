package com.memetrade.identity.api;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Contract C10 of 261201-bot-delete-discovery U5 (BR4.1, BR4.5; Q1 of the Functional Design): the first login of every
 * guest account. The account of a guest is created at its first signed login (the redemption of the invitation), so the
 * creation of its BETA_USER is that login. Read ACROSS the tenants, only by {@code com.memetrade.administration}
 * (ArchUnit, SD-7); the ADMIN accounts and the anonymized ones are left out; no wallet leaves it.
 */
public interface FirstLogin {

    /** One row per guest account (tenant), the earliest creation of its BETA_USER users. */
    List<GuestFirstLogin> guestFirstLogins();

    record GuestFirstLogin(UUID tenantId, Instant firstLoginAt) {

        public GuestFirstLogin {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(firstLoginAt, "firstLoginAt");
        }
    }
}
