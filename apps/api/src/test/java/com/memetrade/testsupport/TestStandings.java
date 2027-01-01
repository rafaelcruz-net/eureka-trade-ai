package com.memetrade.testsupport;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261229-cadastro-usuario U4: puts an account of a test in a standing other than ACTIVE. Only the tests about the
 * standing use it; the gate is never turned off to make another test pass.
 */
public final class TestStandings {

    /** Easy to find in a response or a log it must never be in. */
    public static final String BLOCK_REASON = "Motivo sintetico do bloqueio 7413";

    private TestStandings() {}

    /** The account loses its registration: REGISTRATION_PENDING. */
    public static void makePending(JdbcClient jdbc, UUID userId) {
        for (String table : new String[] {"user_registration", "registration_refusal"}) {
            jdbc.sql("delete from " + table + " where user_id = :user")
                    .param("user", userId)
                    .update();
        }
    }

    /** The registration of the account was refused: REGISTRATION_REFUSED. */
    public static void makeRefused(JdbcClient jdbc, UUID tenantId, UUID userId) {
        makePending(jdbc, userId);
        jdbc.sql("insert into registration_refusal (user_id, tenant_id, reason, refused_at)"
                        + " values (:user, :tenant, 'CPF_IN_USE', now())")
                .param("user", userId)
                .param("tenant", tenantId)
                .update();
    }

    /**
     * The refusal of a registration inside the transaction of the caller: the account held exclusively, then the mark.
     * Only a person without a registration is refused, so it is taken away in the same transaction.
     */
    public static void refuseHoldingTheAccount(JdbcClient jdbc, UUID tenantId, UUID userId) {
        jdbc.sql("select 1 from app_user where user_id = :user for no key update")
                .param("user", userId)
                .query(Integer.class)
                .single();
        makeRefused(jdbc, tenantId, userId);
    }

    /** Back to ACTIVE. */
    public static void makeActive(JdbcClient jdbc, UUID tenantId, UUID userId) {
        makePending(jdbc, userId);
        unblock(jdbc, userId);
        TestRegistrations.insert(jdbc, tenantId, userId);
    }

    /** What a block by an administrator writes (U7): BLOCKED, whatever the registration. Every test takes its own away. */
    public static void block(JdbcClient jdbc, UUID tenantId, UUID userId) {
        jdbc.sql("insert into account_block (user_id, tenant_id, reason, admin_id, blocked_at)"
                        + " values (:user, :tenant, :reason, :user, now())")
                .param("user", userId)
                .param("tenant", tenantId)
                .param("reason", BLOCK_REASON)
                .update();
    }

    /** The block of the account leaves, and nothing else. */
    public static void unblock(JdbcClient jdbc, UUID userId) {
        jdbc.sql("delete from account_block where user_id = :user")
                .param("user", userId)
                .update();
    }

    /** No block stays: the database is shared and the gauge and the list count them all. */
    public static void noBlocks(JdbcClient jdbc) {
        jdbc.sql("delete from account_block").update();
    }

    /** A block inside the transaction of the caller: the account held exclusively, then the row. */
    public static void blockHoldingTheAccount(JdbcClient jdbc, UUID tenantId, UUID userId) {
        jdbc.sql("select 1 from app_user where user_id = :user for no key update")
                .param("user", userId)
                .query(Integer.class)
                .single();
        block(jdbc, tenantId, userId);
    }
}
