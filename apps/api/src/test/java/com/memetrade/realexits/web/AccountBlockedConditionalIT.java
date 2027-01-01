package com.memetrade.realexits.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.memetrade.realexits.AbstractRealExitsIT;
import com.memetrade.testsupport.TestStandings;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** 261229-cadastro-usuario U7, Step 7 (BR4.4, NFR5.2): a blocked person cancels an automatic exit and creates none. */
class AccountBlockedConditionalIT extends AbstractRealExitsIT {

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    @Test
    void anAutomaticExitIsCancelledAndNoneIsCreated() throws Exception {
        Signed signed = signedRealBot("AUTO_EXITS", 5_000L);
        UUID conditional = conditional(signed.setup(), "OPEN", 5_000L);
        TestStandings.block(jdbc, signed.person().tenantId(), signed.person().userId());

        assertThat(call(signed.person(), delete("/api/v1/real/conditional-orders/" + conditional))
                        .getStatus())
                .isEqualTo(202);
        assertThat(conditionalState(conditional)).isEqualTo("CANCELLING");
        assertThat(body(call(
                                signed.person(),
                                post("/api/v1/real/conditional-orders").content("{}")))
                        .get("code")
                        .asText())
                .isEqualTo("ACCOUNT_BLOCKED");
    }
}
