package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.RegistrationView;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.RegistrationReading;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestRegistrations;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U6, Step 3, written before the code (BR1.1, BR4.3; NFR1.2, NFR4.3, NFR8.10): the stored
 * registration is read with its version and the mask, for its own tenant only.
 */
class CpfMaskerReadingIT extends AbstractPostgresIT {

    @Autowired
    private RegistrationReading reading;

    @Autowired
    private RegistrationService registrations;

    @Autowired
    private PlatformTransactionManager transactions;

    @Test
    void theRegistrationIsReadWithTheVersionAndTheMask() {
        TestAccounts.Seeded person = registered(7001);

        RegistrationView view = reading.find(person.tenantId(), person.userId()).orElseThrow();

        assertThat(view)
                .isEqualTo(new RegistrationView(
                        TestRegistrations.FULL_NAME,
                        TestRegistrations.EMAIL,
                        "BR",
                        LocalDate.parse(TestRegistrations.BIRTH_DATE),
                        Optional.of("***." + TestCpfs.punctuated(7001).substring(4, 11) + "-**"),
                        1));
        assertThat(view.toString())
                .doesNotContain(TestRegistrations.FULL_NAME, TestRegistrations.EMAIL, "1990", "***.", "BR");
        assertThat(reading.find(UUID.randomUUID(), person.userId())).isEmpty();
        assertThat(reading.find(person.tenantId(), UUID.randomUUID())).isEmpty();
    }

    @Test
    void whoHasNoCpfHasNoMask() {
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());

        assertThat(reading.find(person.tenantId(), person.userId())
                        .orElseThrow()
                        .cpfMasked())
                .isEmpty();
    }

    @Test
    void aDamagedCpfCoversTheMaskAndNotTheRest() {
        TestAccounts.Seeded person = registered(7002);
        jdbc.sql("update user_registration set cpf_encrypted = set_byte(cpf_encrypted, 20,"
                        + " (get_byte(cpf_encrypted, 20) + 1) % 256) where user_id = :u")
                .param("u", person.userId())
                .update();

        RegistrationView view = reading.find(person.tenantId(), person.userId()).orElseThrow();

        assertThat(view.cpfMasked()).contains(CpfMasker.FULL_MASK);
        assertThat(view.fullName()).isEqualTo(TestRegistrations.FULL_NAME);
    }

    private TestAccounts.Seeded registered(int cpf) {
        TestAccounts.Seeded person = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", person.userId())
                .update();
        new TransactionTemplate(transactions).executeWithoutResult(status -> assertThat(registrations.create(
                        person.tenantId(), person.userId(), TestRegistrations.brazil(cpf), Optional.empty()))
                .isInstanceOf(RegistrationService.Creation.Created.class));
        return person;
    }
}
