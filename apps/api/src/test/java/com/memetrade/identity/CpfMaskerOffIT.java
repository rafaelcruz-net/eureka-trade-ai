package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.identity.domain.registration.RegistrationReading;
import com.memetrade.identity.infra.cpf.CpfVault;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

/**
 * 261229-cadastro-usuario U6, Step 3, written before the code (BR5.1; NFR8.8; SD-4): with the switch off the stored
 * registration is still read, because the copy of the data and the deletion go on.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class CpfMaskerOffIT extends AbstractPostgresIT {

    @Autowired
    private RegistrationReading reading;

    @Test
    void theStoredCpfIsStillMaskedAndAValueOfAnotherKeyIsWhollyCovered() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());

        store(person, "c");
        assertThat(mask(person)).isEqualTo("***." + TestCpfs.punctuated(7101).substring(4, 11) + "-**");

        store(person, "z");
        assertThat(mask(person)).isEqualTo(CpfMasker.FULL_MASK);
    }

    private String mask(TestAccounts.Seeded person) {
        return reading.find(person.tenantId(), person.userId())
                .orElseThrow()
                .cpfMasked()
                .orElseThrow();
    }

    /** What the api wrote while the switch was on; the key of the test configuration is 32 letters "c". */
    private void store(TestAccounts.Seeded person, String key) {
        ProtectedCpf cpf = new CpfVault(bytes(key), bytes("h"), new SecureRandom(), () -> {})
                .protect(person.userId(), Cpf.parse(TestCpfs.number(7101)).orElseThrow());
        jdbc.sql("update user_registration set country = 'BR', cpf_encrypted = :value, cpf_key_version = 1,"
                        + " cpf_fingerprint = :mark where user_id = :id")
                .param("value", cpf.encrypted())
                .param("mark", cpf.fingerprint())
                .param("id", person.userId())
                .update();
    }

    private static byte[] bytes(String letter) {
        return letter.repeat(32).getBytes(StandardCharsets.US_ASCII);
    }
}
