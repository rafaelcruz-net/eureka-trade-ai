package com.memetrade.realexecution.infra;

import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U7 (BR3.2): the cases of {@link AccountBlockedRealIT} with the registration off. */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class AccountBlockedRealOffIT extends AccountBlockedRealIT {}
