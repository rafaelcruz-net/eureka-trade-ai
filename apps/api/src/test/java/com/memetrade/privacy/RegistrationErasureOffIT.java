package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.TestStandings;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/**
 * 261229-cadastro-usuario U4, Step 6, written before the code (BR7.1, BR7.2, NFR2.4): turning the registration off never
 * keeps a refusal already stored out of the reach of a deletion.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class RegistrationErasureOffIT extends AbstractAnonymizationIT {

    @Test
    void theRefusalTheReasonsAndTheCopiesLeaveWithTheRegistrationOff() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        jdbc.sql("insert into registration_refusal (user_id, tenant_id, reason, refused_at)"
                        + " values (:u, :t, 'UNDERAGE', now())")
                .param("u", person.userId())
                .param("t", person.tenantId())
                .update();

        // 261229-cadastro-usuario U6, Step 8, written before the code (BR5.3): the reasons and the copies too.
        jdbc.sql("insert into admin_action_reason (reason_id, tenant_id, user_id, action, reason, admin_id, created_at)"
                        + " values (gen_random_uuid(), :t, :u, 'REGISTRATION_CORRECTED', 'Motivo de teste', :a, now())")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("a", deletion.admin().userId())
                .update();
        jdbc.sql("insert into data_subject_request (request_id, tenant_id, user_id, type, origin, details, status,"
                        + " received_at, due_at, closed_at, identity_verified, access_summary) values"
                        + " (gen_random_uuid(), :t, :u, 'ACCESS', 'ACCOUNT', 'Pedido', 'DONE', now(),"
                        + " now() + interval '15 days', now(), false, '{\"walletMasked\": \"Abcd…wxyz\","
                        + " \"provider\": \"PHANTOM\", \"accountCreatedAt\": \"2026-01-01T00:00:00Z\","
                        + " \"lastLoginAt\": null, \"acceptedVersions\": [], \"botCount\": 0, \"paperOrderCount\": 0,"
                        + " \"feedbackCount\": 0, \"requests\": [], \"registration\": null}')")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();

        // 261229-cadastro-usuario U7, Step 8, written before the code (BR5.1): the block too.
        TestStandings.block(jdbc, person.tenantId(), person.userId());

        anonymize(deletion);

        assertThat(jdbc.sql("select count(*) from account_block where user_id = :u")
                        .param("u", person.userId())
                        .query(Long.class)
                        .single())
                .isZero();

        assertThat(jdbc.sql("select (select count(*) from admin_action_reason where user_id = :u)"
                                + " + (select count(*) from data_subject_request where user_id = :u"
                                + " and access_summary -> 'registration' is not null)")
                        .param("u", person.userId())
                        .query(Long.class)
                        .single())
                .isZero();

        assertThat(jdbc.sql("select count(*) from registration_refusal where user_id = :u")
                        .param("u", person.userId())
                        .query(Long.class)
                        .single())
                .isZero();
    }
}
