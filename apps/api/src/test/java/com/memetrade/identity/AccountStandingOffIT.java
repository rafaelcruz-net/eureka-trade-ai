package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.TestWallet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U4, Step 7, written before the code (BR7.2, NFR7.1): with the registration off nobody is held,
 * not even an account already refused, and no request reads the standing.
 */
@Import(CountingDataSourceConfig.class)
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class AccountStandingOffIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void aRefusedAccountUsesTheProductAndNothingIsRead() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        String token = auth.accessToken(auth.login(wallet));
        TestStandings.makeRefused(jdbc, seeded.tenantId(), seeded.userId());
        CountingDataSourceConfig.LOG.clear();

        for (String path : new String[] {"/api/v1/strategy-templates", "/api/v1/account", "/api/v1/bots"}) {
            assertThat(mvc.perform(get(path).header("Authorization", "Bearer " + token))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .as(path)
                    .isEqualTo(200);
        }

        assertThat(CountingDataSourceConfig.LOG.statements()).isNotEmpty();
        assertThat(CountingDataSourceConfig.LOG.count("registration_refusal")).isZero();
    }
}
