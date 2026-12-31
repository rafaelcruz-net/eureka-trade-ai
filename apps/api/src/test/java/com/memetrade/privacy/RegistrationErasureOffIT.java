package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/**
 * 261229-cadastro-usuario U4, Step 6, written before the code (BR7.1, BR7.2, NFR2.4): turning the registration off never
 * keeps a refusal already stored out of the reach of a deletion.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class RegistrationErasureOffIT extends AbstractAnonymizationIT {

    @Test
    void theRefusalLeavesWithTheRegistrationOff() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        jdbc.sql("insert into registration_refusal (user_id, tenant_id, reason, refused_at)"
                        + " values (:u, :t, 'UNDERAGE', now())")
                .param("u", person.userId())
                .param("t", person.tenantId())
                .update();

        anonymize(deletion);

        assertThat(jdbc.sql("select count(*) from registration_refusal where user_id = :u")
                        .param("u", person.userId())
                        .query(Long.class)
                        .single())
                .isZero();
    }
}
