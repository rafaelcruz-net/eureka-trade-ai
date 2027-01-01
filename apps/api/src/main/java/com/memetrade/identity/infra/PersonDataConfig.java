package com.memetrade.identity.infra;

import com.memetrade.identity.api.AccountAnonymizationPort;
import com.memetrade.identity.api.PersonDataPort;
import com.memetrade.identity.domain.anonymization.AccountAnonymizationRepository;
import com.memetrade.identity.domain.anonymization.AccountAnonymizationService;
import com.memetrade.identity.domain.person.PersonDataRepository;
import com.memetrade.identity.domain.person.PersonDataService;
import com.memetrade.identity.domain.registration.RegistrationReading;
import com.memetrade.identity.domain.signature.Ed25519SignatureVerifier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** J1 of u4-data-requests: the person data port Identity offers to Privacy. */
@Configuration(proxyBeanMethods = false)
public class PersonDataConfig {

    /**
     * The registration is read only in the process of the API, the one with its keys; the worker has this port too, but
     * no route that asks for a summary, and there the call would fail instead of leaving the registration out.
     */
    @Bean
    public PersonDataPort personDataPort(
            PersonDataRepository people,
            ObjectProvider<RegistrationReading> registrations,
            Ed25519SignatureVerifier verifier) {
        return new PersonDataService(
                people, (tenantId, userId) -> registrations.getObject().find(tenantId, userId), verifier);
    }

    /** J1 of u5-anonymization: the anonymization of an account, only inside the transaction of Privacy. */
    @Bean
    public AccountAnonymizationPort accountAnonymizationPort(AccountAnonymizationRepository accounts) {
        return new AccountAnonymizationService(accounts);
    }
}
