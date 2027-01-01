package com.memetrade.botwallet;

import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U7 (BR4.3): {@link AbstractAccountBlockedWalletIT} with the REAL off. */
@TestPropertySource(properties = "memetrade.real.enabled=false")
class AccountBlockedWalletRealOffIT extends AbstractAccountBlockedWalletIT {}
