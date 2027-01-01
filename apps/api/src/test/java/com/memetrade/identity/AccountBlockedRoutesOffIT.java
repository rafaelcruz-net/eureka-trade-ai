package com.memetrade.identity;

import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U7 (NFR4.2): the cases of {@link AccountBlockedRoutesIT} with the registration off. */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class AccountBlockedRoutesOffIT extends AccountBlockedRoutesIT {}
