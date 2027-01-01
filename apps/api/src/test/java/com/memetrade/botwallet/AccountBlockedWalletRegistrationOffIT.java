package com.memetrade.botwallet;

import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U7 (BR4.3): {@link AbstractAccountBlockedWalletIT} with the registration off. */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class AccountBlockedWalletRegistrationOffIT extends AbstractAccountBlockedWalletIT {}
