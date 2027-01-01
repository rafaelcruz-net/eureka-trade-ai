package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.memetrade.testsupport.AbstractU9IT;
import com.memetrade.testsupport.TestStandings;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

/** 261229-cadastro-usuario U7 (BR3.6, NFR4.3): a block closes the live panel with the registration off too. */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class DashboardAccountBlockedOffIT extends AbstractU9IT {

    @Autowired
    private DashboardMarkPoller poller;

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    @Test
    void theChannelOfABlockedAccountEnds() throws Exception {
        Session guest = newSession();
        mvc.perform(get("/api/v1/stream/dashboard")
                        .header("Authorization", guest.bearer())
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andReturn();
        assertThat(poller.openChannelsOf(guest.person())).isEqualTo(1);
        TestStandings.block(jdbc, guest.person().tenantId(), guest.person().userId());

        clock.advance(Duration.ofSeconds(16));
        try {
            poller.pollOnce();
        } finally {
            clock.advance(Duration.ofSeconds(-16));
        }

        assertThat(poller.openChannelsOf(guest.person())).isZero();
    }
}
