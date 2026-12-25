package com.memetrade.sitevisits.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.sitevisits.web.SiteVisitMetrics.Outcome;
import com.memetrade.testsupport.MutableClock;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

/** 261221-site-comercial U6, Step 5 (SD-1, OD-1; BR1.5, BR2.3, BR2.6): what the entry reads, counts and passes on. */
class VisitGateFilterTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final MutableClock clock = new MutableClock();
    private final VisitIpLimiter limiter = new VisitIpLimiter(60, clock);
    private final AtomicInteger bytesRead = new AtomicInteger();
    private final VisitGateFilter filter = filter(limiter);

    @Test
    void everyResultExistsWithZeroFromTheStart() {
        assertThat(registry.find("site_visits_total").counters())
                .extracting(counter -> counter.getId().getTag("outcome"))
                .containsExactlyInAnyOrder("counted", "robot", "ip_limit", "body", "mode", "key", "failure");
        assertThat(total()).isZero();
    }

    @Test
    void aDeclaredBodyIsRefusedWithoutReadingIt() throws Exception {
        MockHttpServletResponse response = call(filter, request(1, true), failingChain());

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("VALIDATION_FAILED", "\"body\"");
        assertThat(bytesRead).hasValue(0);
        assertThat(counted("body")).isEqualTo(1);
    }

    @Test
    void aBodyWithoutADeclaredSizeIsRefusedAtItsFirstByte() throws Exception {
        assertThat(call(filter, request(50_000, false), failingChain()).getStatus())
                .isEqualTo(400);
        assertThat(bytesRead).hasValue(1);
        assertThat(counted("body")).isEqualTo(1);

        // Without a size and without a byte there is no body.
        assertThat(call(filter, request(0, false), told(Outcome.COUNTED)).getStatus())
                .isEqualTo(204);
        assertThat(call(filter, request(0, true), told(Outcome.COUNTED)).getStatus())
                .isEqualTo(204);
        assertThat(counted("counted")).isEqualTo(2);
    }

    /** Without a session, neither may count as a failure of the api: five of those fire an alarm. */
    @Test
    void aFormWithPartsAndABodyThatBreaksAreRefusedAsABody() throws Exception {
        for (String type : new String[] {"multipart/form-data", "Multipart/Mixed; boundary=x"}) {
            MockHttpServletRequest form = request(0, true);
            form.setContentType(type);
            assertThat(call(filter, form, failingChain()).getStatus()).as(type).isEqualTo(400);
        }

        assertThat(call(filter, brokenBody(), failingChain()).getStatus()).isEqualTo(400);

        // The caller is gone, so the answer cannot be written either.
        filter.doFilter(
                brokenBody(),
                new MockHttpServletResponse() {
                    @Override
                    public ServletOutputStream getOutputStream() {
                        return new ServletOutputStream() {
                            @Override
                            public void write(int value) throws IOException {
                                throw new IOException("gone");
                            }

                            @Override
                            public boolean isReady() {
                                return true;
                            }

                            @Override
                            public void setWriteListener(WriteListener listener) {
                                throw new UnsupportedOperationException();
                            }
                        };
                    }
                },
                failingChain());

        assertThat(counted("body")).isEqualTo(4);
        assertThat(counted("failure")).isZero();
    }

    /** Each call also breaks every later check, so the answer proves which one came first. */
    @Test
    void theLimitComesBeforeTheBodyAndTheBodyBeforeTheMode() throws Exception {
        VisitGateFilter one = filter(new VisitIpLimiter(1, clock));
        MockHttpServletRequest both = request(1, true);
        both.setQueryString("mode=REAL");
        assertThat(call(one, both, failingChain()).getStatus()).isEqualTo(400);

        MockHttpServletResponse limited = call(one, both, failingChain());

        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(limited.getHeader("Retry-After")).isEqualTo("60");
        assertThat(limited.getContentAsString()).contains("RATE_LIMITED");
        assertThat(counted("body")).isEqualTo(1);
        assertThat(counted("ip_limit")).isEqualTo(1);
    }

    @Test
    void theWaitIsRoundedUpToAtLeastOneSecond() throws Exception {
        VisitGateFilter one = filter(new VisitIpLimiter(1, clock));
        call(one, request(0, true), told(Outcome.COUNTED));
        clock.advance(Duration.ofMillis(59_800));

        MockHttpServletResponse refused = call(one, request(0, true), failingChain());

        assertThat(refused.getStatus()).isEqualTo(429);
        assertThat(refused.getHeader("Retry-After")).isEqualTo("1");
    }

    @Test
    void onlyAModeOtherThanPaperInTheQueryIsRefused() throws Exception {
        for (String query : new String[] {"mode=REAL", "mode=paper", "mode", "mode=PAPER&mode=REAL"}) {
            MockHttpServletRequest declared = request(0, true);
            declared.setQueryString(query);
            MockHttpServletResponse response = call(filter, declared, failingChain());
            assertThat(response.getStatus()).as(query).isEqualTo(403);
            assertThat(response.getContentAsString()).contains("REAL_MODE_UNAVAILABLE");
        }
        MockHttpServletRequest paper = request(0, true);
        paper.setQueryString("mode=PAPER&x=1");
        assertThat(call(filter, paper, told(Outcome.COUNTED)).getStatus()).isEqualTo(204);

        assertThat(counted("mode")).isEqualTo(4);
        assertThat(counted("counted")).isEqualTo(1);
    }

    @Test
    void theResultFollowsWhatTheControllerToldAndWhoAnswered() throws Exception {
        call(filter, request(0, true), told(Outcome.COUNTED));
        call(filter, request(0, true), told(Outcome.ROBOT));
        call(filter, request(0, true), answering(400, false));
        assertThat(counted("counted")).isEqualTo(1);
        assertThat(counted("robot")).isEqualTo(1);
        assertThat(counted("key")).isEqualTo(1);
        assertThat(counted("failure")).isZero();

        // A technical error, and any answer the route does not foresee.
        call(filter, request(0, true), answering(503, true));
        call(filter, request(0, true), answering(400, true));
        call(filter, request(0, true), answering(204, true));
        call(filter, request(0, true), answering(401, false));
        assertThat(counted("failure")).isEqualTo(4);
        assertThat(total()).isEqualTo(7);
    }

    @Test
    void anExceptionIsAFailureAndGoesOnToTheContainer() {
        FilterChain broken = (request, response) -> {
            throw new IllegalStateException("broken");
        };

        assertThatThrownBy(() -> call(filter, request(0, true), broken)).isInstanceOf(IllegalStateException.class);
        assertThat(counted("failure")).isEqualTo(1);
    }

    @Test
    void otherSpellingsAreNotFoundAndOtherMethodsAndPathsAreNotTouched() throws Exception {
        MockHttpServletRequest spelled = request(0, true);
        spelled.setRequestURI("/api/v1/site/%76isits");
        assertThat(call(filter, spelled, failingChain()).getStatus()).isEqualTo(404);

        MockHttpServletRequest get = new MockHttpServletRequest("GET", VisitGateFilter.ROUTE);
        MockHttpServletRequest other = new MockHttpServletRequest("POST", "/api/v1/feedback");
        assertThat(call(filter, get, answering(202, true)).getStatus()).isEqualTo(202);
        assertThat(call(filter, other, answering(202, true)).getStatus()).isEqualTo(202);

        assertThat(limiter.trackedOrigins()).isZero();
        assertThat(total()).isZero();
    }

    private VisitGateFilter filter(VisitIpLimiter windows) {
        return new VisitGateFilter(
                windows,
                request -> "203.0.113.7",
                new SiteVisitMetrics(registry),
                new ProblemWriter(new ObjectMapper()));
    }

    private double counted(String outcome) {
        return registry.get("site_visits_total")
                .tag("outcome", outcome)
                .counter()
                .count();
    }

    private double total() {
        return registry.find("site_visits_total").counters().stream()
                .mapToDouble(Counter::count)
                .sum();
    }

    private static MockHttpServletResponse call(VisitGateFilter gate, MockHttpServletRequest request, FilterChain chain)
            throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        gate.doFilter(request, response, chain);
        return response;
    }

    private static FilterChain failingChain() {
        return (request, response) -> {
            throw new AssertionError("the request must not go on");
        };
    }

    private static FilterChain told(Outcome outcome) {
        return (request, response) -> {
            request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, "handler");
            request.setAttribute(SiteVisitController.OUTCOME, outcome);
            ((HttpServletResponse) response).setStatus(204);
        };
    }

    private static FilterChain answering(int status, boolean byTheController) {
        return (request, response) -> {
            if (byTheController) {
                request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, "handler");
            }
            ((HttpServletResponse) response).setStatus(status);
        };
    }

    /** A body without a declared size, cut by the caller before its first byte. */
    private static MockHttpServletRequest brokenBody() {
        return new MockHttpServletRequest("POST", VisitGateFilter.ROUTE) {
            @Override
            public ServletInputStream getInputStream() {
                return new ServletInputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("cut");
                    }

                    @Override
                    public boolean isFinished() {
                        return false;
                    }

                    @Override
                    public boolean isReady() {
                        return true;
                    }

                    @Override
                    public void setReadListener(ReadListener listener) {
                        throw new UnsupportedOperationException();
                    }
                };
            }
        };
    }

    /** A request whose body counts the bytes taken from it. */
    private MockHttpServletRequest request(int size, boolean declared) {
        ByteArrayInputStream body = new ByteArrayInputStream(new byte[size]);
        return new MockHttpServletRequest("POST", VisitGateFilter.ROUTE) {
            @Override
            public long getContentLengthLong() {
                return declared ? size : -1;
            }

            @Override
            public ServletInputStream getInputStream() {
                return new ServletInputStream() {
                    @Override
                    public int read() {
                        int value = body.read();
                        if (value >= 0) {
                            bytesRead.incrementAndGet();
                        }
                        return value;
                    }

                    @Override
                    public boolean isFinished() {
                        return body.available() == 0;
                    }

                    @Override
                    public boolean isReady() {
                        return true;
                    }

                    @Override
                    public void setReadListener(ReadListener listener) {
                        throw new UnsupportedOperationException();
                    }
                };
            }
        };
    }
}
