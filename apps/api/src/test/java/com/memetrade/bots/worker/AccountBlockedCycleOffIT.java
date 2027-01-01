package com.memetrade.bots.worker;

import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U7 (BR3.2): the cases of {@link AccountBlockedCycleIT} with the registration off. */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class AccountBlockedCycleOffIT extends AccountBlockedCycleIT {}
