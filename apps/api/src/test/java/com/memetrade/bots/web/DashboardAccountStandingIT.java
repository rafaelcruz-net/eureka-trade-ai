package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.testsupport.AbstractU9IT;
import com.memetrade.testsupport.TestStandings;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MvcResult;

/**
 * 261229-cadastro-usuario U4, Step 12 (BR4.7; NFR7.11, NFR8.9; SD-7): an open live channel ends, before the next event,
 * when the account is no longer ACTIVE or nobody can say it; its slot comes back, and a quiet round asks nothing.
 */
class DashboardAccountStandingIT extends AbstractU9IT {

    private static final Duration HEARTBEAT = Duration.ofSeconds(16);

    @Autowired
    private DashboardMarkPoller poller;

    @MockitoSpyBean
    private AccountStandings standings;

    @AfterEach
    void readable() {
        reset(standings);
        TestStandings.noBlocks(jdbc);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "REFUSED", "BLOCKED"})
    void theChannelOfAnAccountNoLongerActiveEndsBeforeTheNextEvent(String standing) throws Exception {
        Session guest = newSession();
        MvcResult stream = open(guest);
        String sent = stream.getResponse().getContentAsString();
        if (standing.equals("PENDING")) {
            TestStandings.makePending(jdbc, guest.person().userId());
        } else if (standing.equals("BLOCKED")) {
            TestStandings.block(jdbc, guest.person().tenantId(), guest.person().userId());
        } else {
            TestStandings.makeRefused(
                    jdbc, guest.person().tenantId(), guest.person().userId());
        }

        aRoundWithAHeartbeat();

        assertEnded(guest, stream, sent);
        assertThat(open(guest).getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void withoutAnAnswerTheChannelEndsToo() throws Exception {
        Session guest = newSession();
        MvcResult stream = open(guest);
        String sent = stream.getResponse().getContentAsString();
        doThrow(new AccountStandingUnavailable("synthetic")).when(standings).standing(any(), any());

        aRoundWithAHeartbeat();

        assertEnded(guest, stream, sent);
    }

    /** NFR7.11: one read per channel in a round with something to send; none in a quiet one nor for the first events. */
    @Test
    void aRoundReadsTheStandingOnceAndOnlyWithSomethingToSend() throws Exception {
        Session guest = newSession();
        UUID tenant = guest.person().tenantId();
        UUID user = guest.person().userId();
        MvcResult stream = open(guest);
        verify(standings, times(1)).standing(tenant, user); // The gate of the route.
        clearInvocations(standings);

        poller.pollOnce();
        verify(standings, never()).standing(tenant, user);

        aRoundWithAHeartbeat();
        verify(standings, times(1)).standing(tenant, user);
        assertThat(stream.getResponse().getContentAsString()).contains("event:heartbeat");
        assertThat(poller.openChannelsOf(guest.person())).isEqualTo(1);
    }

    private void aRoundWithAHeartbeat() {
        clock.advance(HEARTBEAT);
        try {
            poller.pollOnce();
        } finally {
            clock.advance(HEARTBEAT.negated());
        }
    }

    private void assertEnded(Session guest, MvcResult stream, String sent) throws Exception {
        assertThat(stream.getResponse().getContentAsString()).isEqualTo(sent);
        assertThat(poller.openChannelsOf(guest.person())).isZero();
    }

    private MvcResult open(Session guest) throws Exception {
        return mvc.perform(get("/api/v1/stream/dashboard")
                        .header("Authorization", guest.bearer())
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andReturn();
    }
}
