package com.memetrade.botwallet;

import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U4 (BR4.2): the cases of {@link AbstractAccountStandingWalletIT} with the REAL off. */
@TestPropertySource(properties = "memetrade.real.enabled=false")
class AccountStandingWalletRealOffIT extends AbstractAccountStandingWalletIT {}
