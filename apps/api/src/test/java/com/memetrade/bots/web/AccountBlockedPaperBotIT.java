package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.application.BotCommandService;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.testsupport.AbstractU9IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.U5Bots;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 261229-cadastro-usuario U7, Step 7 (BR4.5; AC6.2.5): a blocked person sees and stops a PAPER bot, and nothing else. */
class AccountBlockedPaperBotIT extends AbstractU9IT {

    @Autowired
    private BotCommandService commands;

    @Autowired
    private JdbcBotRepository botRepository;

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    @Test
    void aBlockedPersonSeesAndStopsThePaperBot() throws Exception {
        Session guest = newSession();
        U5Bots fixtures = new U5Bots(commands, botRepository, CycleAuthContext::as);
        UUID bot = fixtures.active(guest.person(), newToken());
        TestStandings.block(jdbc, guest.person().tenantId(), guest.person().userId());
        String route = "/api/v1/bots/" + bot;

        assertThat(call(guest, get(route)).getStatus()).isEqualTo(200);
        assertThat(call(guest, get(route + "/positions")).getStatus()).isEqualTo(200);
        for (String closed : new String[] {"/commands/pause", "/commands/start", "/commands/resume"}) {
            JsonNode refused = json.readTree(call(guest, post(route + closed)).getContentAsString());
            assertThat(refused.get("code").asText()).as(closed).isEqualTo("ACCOUNT_BLOCKED");
        }
        assertThat(fixtures.bot(guest.person(), bot).status().state()).isEqualTo(BotState.ACTIVE);

        assertThat(call(guest, post(route + "/commands/stop")).getStatus()).isEqualTo(200);

        assertThat(fixtures.bot(guest.person(), bot).status().state()).isEqualTo(BotState.STOPPED);
    }

    private MockHttpServletResponse call(Session guest, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", guest.bearer())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse();
    }
}
