package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.testsupport.TestRegistrations;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/**
 * 261229-cadastro-usuario U6, Step 7, written before the code (BR5.1, NFR8.8): turning the registration off never takes
 * from the copy what is stored, and a CPF that cannot be read is wholly covered.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class AccessSummaryRegistrationOffIT extends AbstractDataRequestIT {

    @Test
    void theCopyStillHasTheRegistrationWithTheRegistrationOff() throws Exception {
        WalletGuest guest = newWalletGuest();
        jdbc.sql("update user_registration set country = 'BR', cpf_encrypted = decode(repeat('ab', 40), 'hex'),"
                        + " cpf_key_version = 1, cpf_fingerprint = :mark where user_id = :u")
                .param("mark", "off-" + guest.principal().userId())
                .param("u", guest.principal().userId())
                .update();
        String id = created(guest.bearer(), "ACCESS");

        JsonNode registration = body(calls.adminGet(adminBearer(), id), 200).at("/accessSummaryPreview/registration");

        assertThat(registration.get("fullName").asText()).isEqualTo(TestRegistrations.FULL_NAME);
        assertThat(registration.get("cpfMasked").asText()).isEqualTo(CpfMasker.FULL_MASK);
    }
}
