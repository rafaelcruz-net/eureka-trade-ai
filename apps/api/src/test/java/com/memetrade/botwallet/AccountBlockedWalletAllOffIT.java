package com.memetrade.botwallet;

import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U7 (BR4.3): {@link AbstractAccountBlockedWalletIT} with the REAL and the registration off. */
@TestPropertySource(properties = {"memetrade.real.enabled=false", "memetrade.registration.enabled=false"})
class AccountBlockedWalletAllOffIT extends AbstractAccountBlockedWalletIT {}
