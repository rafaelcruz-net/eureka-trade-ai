package com.memetrade.botwallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;

/**
 * 261229-cadastro-usuario U1, Step 10 (NFR8.5; project.md: the withdrawal and the reading of the bot wallet stay
 * available with the registration pending): with the registration on, an account without one signs in, reads the bot
 * wallet and asks for a withdrawal as today. The wallet does not exist here, so today's answers are 404 and the refusal
 * of the withdrawal itself, never a refusal for the missing registration.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=true")
class RegistrationMissingRoutesIT extends AbstractRealIT {

    @Test
    void anAccountWithoutARegistrationStillReadsTheBotWalletAndWithdraws() throws Exception {
        Person person = signIn(true, true);
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", person.userId())
                .update();

        MockHttpServletResponse read = call(person, get("/api/v1/real/bot-wallet"));
        MockHttpServletResponse withdrawal =
                call(person, post("/api/v1/real/bot-wallet/withdrawals").content("{\"amount\":{\"all\":true}}"));

        assertThat(read.getStatus()).isEqualTo(404);
        assertThat(body(read).get("code").asText()).isEqualTo("NOT_FOUND");
        assertThat(body(withdrawal).get("code").asText()).isEqualTo("BOT_WALLET_NOT_ACTIVE");
    }
}
