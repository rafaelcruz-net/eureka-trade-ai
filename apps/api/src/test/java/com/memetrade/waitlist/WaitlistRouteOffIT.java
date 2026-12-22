package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.waitlist.web.WaitlistIpLimiter;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** 261221-site-comercial U1, Step 12 (BR2.1): with the default settings the route does not exist for anyone. */
class WaitlistRouteOffIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private WaitlistIpLimiter limiter;

    @Autowired
    private MeterRegistry registry;

    @Test
    void theRouteIsOffByDefaultAndCountsAndKeepsNothing() throws Exception {
        WaitlistTables.clear();
        double before = total();

        for (int i = 0; i < 7; i++) {
            MockHttpServletResponse response =
                    WaitlistCalls.email("ana@example.com").send(mvc);
            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(response.getContentAsString()).contains("NOT_FOUND");
            assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(WaitlistCalls.SITE);
        }

        assertThat(limiter.trackedOrigins()).isZero();
        assertThat(total()).isEqualTo(before);
        assertThat(WaitlistTables.requests(jdbc)).isZero();
    }

    /** BR2.6: the origin is checked first, so another site gets 403 whether the route is on or off. */
    @Test
    void anotherOriginIsRefusedBeforeTheSwitch() throws Exception {
        assertThat(WaitlistCalls.email("ana@example.com")
                        .origin("https://evil.example")
                        .send(mvc)
                        .getStatus())
                .isEqualTo(403);
    }

    private double total() {
        return registry.find("waitlist_requests_total").counters().stream()
                .mapToDouble(Counter::count)
                .sum();
    }
}
